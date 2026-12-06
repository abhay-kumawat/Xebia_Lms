package com.abhay.lms.service;

import com.abhay.lms.dto.assessment.AssessmentDtos.PublicCertificateVerificationResponse;
import com.abhay.lms.dto.assessment.AssessmentDtos.StudentCertificateCard;
import com.abhay.lms.entity.auth.Role;
import com.abhay.lms.entity.auth.UserEntity;
import com.abhay.lms.entity.learning.*;
import com.abhay.lms.exception.ResourceNotFoundException;
import com.abhay.lms.repository.*;
import com.abhay.lms.security.AuthenticatedUserPrincipal;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.*;

@Service
public class CertificateService {

    private static final String CODE_CHARS = "23456789ABCDEFGHJKLMNPQRSTUVWXYZ";
    private final SecureRandom secureRandom = new SecureRandom();

    private final IssuedCertificateRepository certificateRepository;
    private final QuizAttemptRepository attemptRepository;
    private final QuizResultRepository resultRepository;
    private final EvaluationRecordRepository evaluationRepository;
    private final QuizRepository quizRepository;
    private final UserRepository userRepository;
    private final CertificateTemplateRepository templateRepository;
    private final AssessmentPolicyService policyService;
    private final PdfCertificateRenderer pdfRenderer;
    private final NotificationService notificationService;
    private final AuditLogService auditLogService;

    public CertificateService(
            IssuedCertificateRepository certificateRepository,
            QuizAttemptRepository attemptRepository,
            QuizResultRepository resultRepository,
            EvaluationRecordRepository evaluationRepository,
            QuizRepository quizRepository,
            UserRepository userRepository,
            CertificateTemplateRepository templateRepository,
            AssessmentPolicyService policyService,
            PdfCertificateRenderer pdfRenderer,
            NotificationService notificationService,
            AuditLogService auditLogService
    ) {
        this.certificateRepository = certificateRepository;
        this.attemptRepository = attemptRepository;
        this.resultRepository = resultRepository;
        this.evaluationRepository = evaluationRepository;
        this.quizRepository = quizRepository;
        this.userRepository = userRepository;
        this.templateRepository = templateRepository;
        this.policyService = policyService;
        this.pdfRenderer = pdfRenderer;
        this.notificationService = notificationService;
        this.auditLogService = auditLogService;
    }

    /**
     * Strict 5-condition eligibility gate + duplicate prevention.
     */
    @Transactional
    public IssuedCertificateEntity issueCertificateForAttempt(Long attemptId, AuthenticatedUserPrincipal actor, boolean forceReissue) {
        QuizAttemptEntity attempt = attemptRepository.findById(attemptId)
                .orElseThrow(() -> new ResourceNotFoundException("Attempt not found: " + attemptId));
        QuizEntity quiz = quizRepository.findById(attempt.getQuizId())
                .orElseThrow(() -> new ResourceNotFoundException("Quiz not found: " + attempt.getQuizId()));
        QuizResultEntity result = resultRepository.findByAttemptId(attemptId)
                .orElseThrow(() -> new IllegalStateException("Result record not found for attempt."));
        EvaluationRecordEntity evaluation = evaluationRepository.findByAttemptId(attemptId)
                .orElseThrow(() -> new IllegalStateException("Evaluation record not found for attempt."));
        UserEntity student = userRepository.findById(attempt.getStudentId())
                .orElseThrow(() -> new ResourceNotFoundException("Student not found."));

        // Condition 1: Student submitted
        if (!Boolean.TRUE.equals(attempt.getLocked()) || attempt.getSubmittedAt() == null) {
            throw new IllegalStateException("Certificate eligibility failed: quiz attempt is not submitted.");
        }
        // Condition 2: Teacher completed evaluation
        if (evaluation.getEvaluationStatus() != EvaluationStatus.COMPLETED
                && evaluation.getEvaluationStatus() != EvaluationStatus.APPROVED
                && evaluation.getEvaluationStatus() != EvaluationStatus.PUBLISHED) {
            throw new IllegalStateException("Certificate eligibility failed: evaluation is not completed.");
        }
        // Condition 3: Final result is published
        if (result.getResultStatus() != ResultStatus.PUBLISHED) {
            throw new IllegalStateException("Certificate eligibility failed: final result has not been published.");
        }
        // Condition 4: Passing criteria met
        if (!Boolean.TRUE.equals(result.getPassed())) {
            throw new IllegalStateException("Certificate eligibility failed: student did not meet the passing criteria.");
        }
        // Condition 5: Certificate issuance enabled on this quiz
        if (!Boolean.TRUE.equals(quiz.getCertificateEnabled())) {
            throw new IllegalStateException("Certificate issuance is disabled for this assessment.");
        }

        Optional<IssuedCertificateEntity> existingValid =
                certificateRepository.findFirstByAttemptIdAndStatus(attemptId, CertificateStatus.VALID);
        if (existingValid.isPresent()) {
            if (!forceReissue) {
                return existingValid.get();
            }
        }

        AssessmentPolicyEntity policy = policyService.getPolicy();
        LocalDateTime expiresAt = policy.getCertificateExpiryDays() != null && policy.getCertificateExpiryDays() > 0
                ? LocalDateTime.now().plusDays(policy.getCertificateExpiryDays())
                : null;

        String newCode = generateUniqueCertificateCode();
        String teacherName = quiz.getTeacherName() != null && !quiz.getTeacherName().isBlank()
                ? quiz.getTeacherName()
                : (evaluation.getEvaluatorName() != null ? evaluation.getEvaluatorName() : "Xebia Academy Faculty");

        String scoreDisplay = String.format(Locale.US, "%.1f / %.1f (%.1f%%)",
                result.getObtainedMarks(), result.getTotalMarks(), result.getPercentage());

        int priorReissueCount = certificateRepository.findByStudentIdOrderByIssuedAtDesc(student.getId()).stream()
                .filter(c -> Objects.equals(c.getAttemptId(), attemptId))
                .mapToInt(c -> c.getReissueCount() != null ? c.getReissueCount() + 1 : 1)
                .max().orElse(0);

        IssuedCertificateEntity created = IssuedCertificateEntity.builder()
                .certificateId(newCode)
                .attemptId(attempt.getId())
                .resultId(result.getId())
                .quizId(quiz.getId())
                .courseId(quiz.getCourseId())
                .certificateType("QUIZ")
                .studentId(student.getId())
                .studentFullName(student.getFullName())
                .courseName(quiz.getCourse() != null && !quiz.getCourse().isBlank() ? quiz.getCourse() : quiz.getTitle())
                .assessmentName(quiz.getTitle())
                .teacherName(teacherName)
                .teacherSignatureText(teacherName)
                .finalScoreDisplay(scoreDisplay)
                .finalPercentage(result.getPercentage())
                .completionDate(attempt.getSubmittedAt())
                .expiresAt(expiresAt)
                .status(CertificateStatus.VALID)
                .reissueCount(forceReissue ? Math.max(1, priorReissueCount) : 0)
                .templateId(quiz.getCertificateTemplateId() != null ? quiz.getCertificateTemplateId() : policyService.getDefaultTemplate().getId())
                .verificationHash(sha256(newCode + "|" + student.getId() + "|" + attempt.getId()))
                .build();

        created = certificateRepository.save(created);

        notificationService.notify(
                student.getId(),
                "Certificate Issued: " + quiz.getTitle(),
                "Congratulations! Your verified certificate (" + created.getCertificateId() + ") is ready to download.",
                NotificationType.CERTIFICATE_ISSUED,
                "CERTIFICATE",
                created.getId(),
                "/student/certificates"
        );

        auditLogService.log(actor, forceReissue ? "REISSUE_CERTIFICATE" : "ISSUE_CERTIFICATE",
                "Certificate", created.getCertificateId(),
                "Issued to " + student.getEmail() + " for attempt #" + attempt.getId());

        return created;
    }

    /**
     * Issues a verified Course Completion Certificate when a student completes an eligible course.
     */
    @Transactional
    public IssuedCertificateEntity issueCourseCertificateIfEligible(
            CourseEntity course,
            UserEntity student,
            CourseProgressEntity progress
    ) {
        if (!Boolean.TRUE.equals(course.getCertificateEnabled())) {
            return null;
        }
        if (!Boolean.TRUE.equals(progress.getCompleted())) {
            return null;
        }

        Optional<IssuedCertificateEntity> existingValid = certificateRepository
                .findFirstByCourseIdAndStudentIdAndCertificateTypeAndStatus(
                        course.getId(), student.getId(), "COURSE", CertificateStatus.VALID);
        if (existingValid.isPresent()) {
            return existingValid.get();
        }

        AssessmentPolicyEntity policy = policyService.getPolicy();
        LocalDateTime expiresAt = policy.getCertificateExpiryDays() != null && policy.getCertificateExpiryDays() > 0
                ? LocalDateTime.now().plusDays(policy.getCertificateExpiryDays())
                : null;

        String newCode = generateUniqueCertificateCode();
        String teacherName = course.getInstructorName() != null && !course.getInstructorName().isBlank()
                ? course.getInstructorName()
                : (course.getAuthor() != null && !course.getAuthor().isBlank() ? course.getAuthor() : "Xebia Academy Faculty");
        double pct = progress.getProgressPercent() != null ? progress.getProgressPercent() : 100.0;
        String scoreDisplay = String.format(Locale.US, "Course Completed (%.0f%%)", pct);

        IssuedCertificateEntity created = IssuedCertificateEntity.builder()
                .certificateId(newCode)
                .courseId(course.getId())
                .certificateType("COURSE")
                .studentId(student.getId())
                .studentFullName(student.getFullName())
                .courseName(course.getTitle())
                .assessmentName(course.getTitle() + " — Course Completion")
                .teacherName(teacherName)
                .teacherSignatureText(teacherName)
                .finalScoreDisplay(scoreDisplay)
                .finalPercentage(pct)
                .completionDate(progress.getCompletedAt() != null ? progress.getCompletedAt() : LocalDateTime.now())
                .expiresAt(expiresAt)
                .status(CertificateStatus.VALID)
                .reissueCount(0)
                .templateId(course.getCertificateTemplateId() != null
                        ? course.getCertificateTemplateId()
                        : policyService.getDefaultTemplate().getId())
                .verificationHash(sha256(newCode + "|" + student.getId() + "|COURSE|" + course.getId()))
                .build();

        created = certificateRepository.save(created);

        notificationService.notify(
                student.getId(),
                "Course Certificate Issued: " + course.getTitle(),
                "Congratulations on completing " + course.getTitle() + "! Certificate ID: " + created.getCertificateId(),
                NotificationType.CERTIFICATE_ISSUED,
                "COURSE_CERTIFICATE",
                course.getId(),
                "/student/certificates"
        );

        auditLogService.log(null, "ISSUE_COURSE_CERTIFICATE",
                "Certificate", created.getCertificateId(),
                "Auto-issued on course completion to " + student.getEmail() + " for course #" + course.getId());

        return created;
    }

    public List<StudentCertificateCard> getCertificatesForStudent(Long studentId) {
        return certificateRepository.findByStudentIdOrderByIssuedAtDesc(studentId).stream()
                .map(c -> new StudentCertificateCard(
                        c.getCertificateId(),
                        c.getAttemptId(),
                        c.getQuizId(),
                        c.getAssessmentName(),
                        c.getCourseName(),
                        c.getTeacherName(),
                        c.getFinalScoreDisplay(),
                        c.getFinalPercentage(),
                        c.getCompletionDate(),
                        c.getIssuedAt(),
                        c.getExpiresAt(),
                        resolveEffectiveStatus(c)
                ))
                .toList();
    }

    public byte[] generateCertificatePdf(String certificateId, AuthenticatedUserPrincipal actor) {
        IssuedCertificateEntity cert = certificateRepository.findByCertificateIdIgnoreCase(certificateId)
                .orElseThrow(() -> new ResourceNotFoundException("Certificate not found: " + certificateId));

        if (actor.role() == Role.STUDENT && !cert.getStudentId().equals(actor.id())) {
            throw new AccessDeniedException("Students can only download their own certificates.");
        }

        CertificateStatus effectiveStatus = resolveEffectiveStatus(cert);
        if (effectiveStatus != CertificateStatus.VALID) {
            throw new IllegalStateException("Certificate cannot be downloaded because it is " + effectiveStatus + ".");
        }

        CertificateTemplateEntity tpl = cert.getTemplateId() != null
                ? templateRepository.findById(cert.getTemplateId()).orElseGet(policyService::getDefaultTemplate)
                : policyService.getDefaultTemplate();
        return pdfRenderer.renderCertificatePdf(cert, tpl);
    }

    public PublicCertificateVerificationResponse verifyPublicCertificate(String certificateId) {
        IssuedCertificateEntity cert = certificateRepository.findByCertificateIdIgnoreCase(certificateId.trim())
                .orElseThrow(() -> new ResourceNotFoundException("Certificate ID '" + certificateId + "' was not found."));

        CertificateStatus effectiveStatus = resolveEffectiveStatus(cert);
        String reason = switch (effectiveStatus) {
            case VALID -> "This credential is authentic and active.";
            case REVOKED -> cert.getRevokeReason() != null ? "Revoked: " + cert.getRevokeReason() : "This certificate has been revoked.";
            case EXPIRED -> "This certificate expired on " + cert.getExpiresAt().toLocalDate() + ".";
        };

        return new PublicCertificateVerificationResponse(
                cert.getCertificateId(),
                cert.getStudentFullName(),
                cert.getCourseName(),
                cert.getAssessmentName(),
                cert.getIssuedAt(),
                cert.getCompletionDate(),
                cert.getExpiresAt(),
                cert.getTeacherName(),
                effectiveStatus,
                reason
        );
    }

    @Transactional
    public IssuedCertificateEntity revokeCertificate(String certificateId, String reason, AuthenticatedUserPrincipal actor) {
        IssuedCertificateEntity cert = certificateRepository.findByCertificateIdIgnoreCase(certificateId)
                .orElseThrow(() -> new ResourceNotFoundException("Certificate not found: " + certificateId));

        cert.setStatus(CertificateStatus.REVOKED);
        cert.setRevokeReason(reason.trim());
        cert.setRevokedAt(LocalDateTime.now());
        IssuedCertificateEntity saved = certificateRepository.save(cert);

        notificationService.notify(
                cert.getStudentId(),
                "Certificate Revoked: " + cert.getCertificateId(),
                "Your certificate for '" + cert.getAssessmentName() + "' was revoked. Reason: " + reason,
                NotificationType.CERTIFICATE_REVOKED,
                "CERTIFICATE",
                cert.getId(),
                "/student/certificates"
        );

        auditLogService.log(actor, "REVOKE_CERTIFICATE", "Certificate", cert.getCertificateId(),
                "Revoked certificate. Reason: " + reason);
        return saved;
    }

    @Transactional
    public IssuedCertificateEntity reissueCertificate(String certificateId, AuthenticatedUserPrincipal actor) {
        IssuedCertificateEntity oldCert = certificateRepository.findByCertificateIdIgnoreCase(certificateId)
                .orElseThrow(() -> new ResourceNotFoundException("Certificate not found: " + certificateId));

        if (oldCert.getStatus() == CertificateStatus.VALID) {
            oldCert.setStatus(CertificateStatus.REVOKED);
            oldCert.setRevokeReason("Superseded by certificate reissue");
            oldCert.setRevokedAt(LocalDateTime.now());
        }
        IssuedCertificateEntity reissued = issueCertificateForAttempt(oldCert.getAttemptId(), actor, true);
        oldCert.setSupersededByCertificateId(reissued.getCertificateId());
        certificateRepository.save(oldCert);
        return reissued;
    }

    public List<IssuedCertificateEntity> listAllCertificates() {
        return certificateRepository.findAllByOrderByIssuedAtDesc();
    }

    public Map<String, Object> getCertificateStats() {
        List<IssuedCertificateEntity> all = certificateRepository.findAll();
        long valid = all.stream().filter(c -> resolveEffectiveStatus(c) == CertificateStatus.VALID).count();
        long revoked = all.stream().filter(c -> resolveEffectiveStatus(c) == CertificateStatus.REVOKED).count();
        long expired = all.stream().filter(c -> resolveEffectiveStatus(c) == CertificateStatus.EXPIRED).count();
        return Map.of(
                "totalCertificates", all.size(),
                "validCertificates", valid,
                "revokedCertificates", revoked,
                "expiredCertificates", expired
        );
    }

    private CertificateStatus resolveEffectiveStatus(IssuedCertificateEntity cert) {
        if (cert.getStatus() == CertificateStatus.REVOKED) {
            return CertificateStatus.REVOKED;
        }
        if (cert.getExpiresAt() != null && cert.getExpiresAt().isBefore(LocalDateTime.now())) {
            return CertificateStatus.EXPIRED;
        }
        return cert.getStatus();
    }

    private String generateUniqueCertificateCode() {
        for (int attempt = 0; attempt < 10; attempt++) {
            StringBuilder sb = new StringBuilder("XEB-2026-");
            for (int i = 0; i < 8; i++) {
                sb.append(CODE_CHARS.charAt(secureRandom.nextInt(CODE_CHARS.length())));
            }
            String candidate = sb.toString();
            if (certificateRepository.findByCertificateIdIgnoreCase(candidate).isEmpty()) {
                return candidate;
            }
        }
        return "XEB-" + System.currentTimeMillis();
    }

    private String sha256(String input) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(input.getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder();
            for (byte b : digest) {
                String h = Integer.toHexString(0xff & b);
                if (h.length() == 1) hex.append('0');
                hex.append(h);
            }
            return hex.toString();
        } catch (Exception e) {
            return UUID.randomUUID().toString().replace("-", "");
        }
    }
}
