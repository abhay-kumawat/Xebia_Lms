package com.abhay.lms.service;

import com.abhay.lms.dto.assessment.AssessmentDtos.*;
import com.abhay.lms.entity.auth.Role;
import com.abhay.lms.entity.auth.UserEntity;
import com.abhay.lms.entity.learning.*;
import com.abhay.lms.exception.ResourceNotFoundException;
import com.abhay.lms.repository.*;
import com.abhay.lms.security.AuthenticatedUserPrincipal;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class TeacherEvaluationService {

    private final QuizRepository quizRepository;
    private final QuizQuestionRepository questionRepository;
    private final QuizAssignmentStudentRepository assignmentStudentRepository;
    private final QuizAttemptRepository attemptRepository;
    private final StudentAnswerRepository answerRepository;
    private final EvaluationRecordRepository evaluationRepository;
    private final QuestionFeedbackRepository feedbackRepository;
    private final QuizResultRepository resultRepository;
    private final IssuedCertificateRepository certificateRepository;
    private final UserRepository userRepository;
    private final QuizManagementService quizManagementService;
    private final QuizAttemptService quizAttemptService;
    private final AssessmentPolicyService policyService;
    private final CertificateService certificateService;
    private final NotificationService notificationService;
    private final AuditLogService auditLogService;
    private final CourseProgressService courseProgressService;

    public TeacherEvaluationService(
            QuizRepository quizRepository,
            QuizQuestionRepository questionRepository,
            QuizAssignmentStudentRepository assignmentStudentRepository,
            QuizAttemptRepository attemptRepository,
            StudentAnswerRepository answerRepository,
            EvaluationRecordRepository evaluationRepository,
            QuestionFeedbackRepository feedbackRepository,
            QuizResultRepository resultRepository,
            IssuedCertificateRepository certificateRepository,
            UserRepository userRepository,
            QuizManagementService quizManagementService,
            QuizAttemptService quizAttemptService,
            AssessmentPolicyService policyService,
            CertificateService certificateService,
            NotificationService notificationService,
            AuditLogService auditLogService,
            CourseProgressService courseProgressService
    ) {
        this.quizRepository = quizRepository;
        this.questionRepository = questionRepository;
        this.assignmentStudentRepository = assignmentStudentRepository;
        this.attemptRepository = attemptRepository;
        this.answerRepository = answerRepository;
        this.evaluationRepository = evaluationRepository;
        this.feedbackRepository = feedbackRepository;
        this.resultRepository = resultRepository;
        this.certificateRepository = certificateRepository;
        this.userRepository = userRepository;
        this.quizManagementService = quizManagementService;
        this.quizAttemptService = quizAttemptService;
        this.policyService = policyService;
        this.certificateService = certificateService;
        this.notificationService = notificationService;
        this.auditLogService = auditLogService;
        this.courseProgressService = courseProgressService;
    }

    public EvaluationDashboardStats getDashboardStats(AuthenticatedUserPrincipal actor) {
        List<QuizAttemptEntity> submitted = loadScopedSubmittedAttempts(actor);
        Set<Long> quizIds = loadScopedQuizIds(actor);

        long totalAssigned = quizIds.stream()
                .mapToLong(qid -> assignmentStudentRepository.findByQuizId(qid).size())
                .sum();
        long totalSubmissions = submitted.size();
        long pending = submitted.stream()
                .filter(a -> a.getStatus() == AttemptStatus.SUBMITTED
                        || a.getStatus() == AttemptStatus.PENDING_TEACHER_EVALUATION
                        || a.getStatus() == AttemptStatus.UNDER_EVALUATION)
                .count();
        long evaluated = submitted.stream()
                .filter(a -> a.getStatus() == AttemptStatus.AUTO_GRADED
                        || a.getStatus() == AttemptStatus.EVALUATION_COMPLETED
                        || a.getStatus() == AttemptStatus.APPROVED
                        || a.getStatus() == AttemptStatus.PUBLISHED)
                .count();
        long passed = submitted.stream()
                .filter(a -> a.getStatus() == AttemptStatus.PUBLISHED && Boolean.TRUE.equals(a.getPassed()))
                .count();
        long failed = submitted.stream()
                .filter(a -> a.getStatus() == AttemptStatus.PUBLISHED && !Boolean.TRUE.equals(a.getPassed()))
                .count();

        return new EvaluationDashboardStats(totalAssigned, totalSubmissions, pending, evaluated, passed, failed);
    }

    public List<SubmissionRowDto> listSubmissions(Long quizId, String statusFilter, AuthenticatedUserPrincipal actor) {
        List<QuizAttemptEntity> attempts = loadScopedSubmittedAttempts(actor);

        return attempts.stream()
                .filter(a -> quizId == null || a.getQuizId().equals(quizId))
                .map(a -> {
                    QuizEntity quiz = quizRepository.findById(a.getQuizId()).orElse(null);
                    UserEntity student = userRepository.findById(a.getStudentId()).orElse(null);
                    EvaluationRecordEntity eval = evaluationRepository.findByAttemptId(a.getId()).orElse(null);
                    QuizResultEntity result = resultRepository.findByAttemptId(a.getId()).orElse(null);
                    String certId = certificateRepository.findFirstByAttemptIdAndStatus(a.getId(), CertificateStatus.VALID)
                            .map(IssuedCertificateEntity::getCertificateId)
                            .orElse(null);

                    return new SubmissionRowDto(
                            a.getId(),
                            a.getQuizId(),
                            quiz != null ? quiz.getTitle() : "Quiz",
                            quiz != null ? quiz.getCourse() : "",
                            a.getStudentId(),
                            student != null ? student.getFullName() : "Student",
                            student != null ? student.getEmail() : "",
                            a.getSubmittedAt(),
                            a.getAutoGradedMarks(),
                            a.getManualMarks(),
                            a.getObtainedMarks(),
                            a.getTotalMarks(),
                            a.getPercentage(),
                            a.getStatus(),
                            eval != null ? eval.getEvaluationStatus() : EvaluationStatus.DRAFT,
                            result != null ? result.getResultStatus() : ResultStatus.UNPUBLISHED,
                            a.getPassed(),
                            certId
                    );
                })
                .filter(row -> statusFilter == null || statusFilter.isBlank()
                        || row.attemptStatus().name().equalsIgnoreCase(statusFilter.trim())
                        || row.evaluationStatus().name().equalsIgnoreCase(statusFilter.trim()))
                .toList();
    }

    public AttemptDetailResponse getSubmissionDetail(Long attemptId, AuthenticatedUserPrincipal actor) {
        QuizAttemptEntity attempt = attemptRepository.findById(attemptId)
                .orElseThrow(() -> new ResourceNotFoundException("Submission attempt not found: " + attemptId));
        QuizEntity quiz = quizRepository.findById(attempt.getQuizId())
                .orElseThrow(() -> new ResourceNotFoundException("Quiz not found"));
        quizManagementService.enforceQuizManagePermission(quiz, actor);
        return quizAttemptService.buildAttemptView(attempt, quiz, true, true);
    }

    @Transactional
    public AttemptDetailResponse evaluateSubmission(
            Long attemptId,
            EvaluateSubmissionRequest req,
            AuthenticatedUserPrincipal actor
    ) {
        QuizAttemptEntity attempt = attemptRepository.findById(attemptId)
                .orElseThrow(() -> new ResourceNotFoundException("Submission attempt not found: " + attemptId));
        QuizEntity quiz = quizRepository.findById(attempt.getQuizId())
                .orElseThrow(() -> new ResourceNotFoundException("Quiz not found"));
        quizManagementService.enforceQuizManagePermission(quiz, actor);

        if (!Boolean.TRUE.equals(attempt.getLocked())) {
            throw new IllegalStateException("Cannot evaluate an attempt that has not been submitted yet.");
        }

        EvaluationRecordEntity eval = evaluationRepository.findByAttemptId(attemptId)
                .orElseGet(() -> EvaluationRecordEntity.builder()
                        .attemptId(attemptId)
                        .autoMarks(attempt.getAutoGradedMarks())
                        .build());
        eval.setEvaluatorId(actor.id());
        eval.setEvaluatorName(actor.fullName() != null ? actor.fullName() : actor.email());
        eval.setOverallFeedback(req.overallFeedback());
        eval = evaluationRepository.save(eval);
        final Long evaluationId = eval.getId();

        Map<Long, QuizQuestionEntity> questionMap = questionRepository.findByQuizIdOrderByOrderIndexAscIdAsc(quiz.getId())
                .stream().collect(Collectors.toMap(QuizQuestionEntity::getId, q -> q));

        if (req.questionGrades() != null) {
            for (QuestionGradeInput gradeIn : req.questionGrades()) {
                QuizQuestionEntity q = questionMap.get(gradeIn.questionId());
                if (q == null) continue;

                double maxMarks = q.getMarks() != null ? q.getMarks() : 1.0;
                double clamped = Math.max(0.0, Math.min(maxMarks, gradeIn.marksAwarded()));

                StudentAnswerEntity ans = answerRepository.findByAttemptIdAndQuestionId(attemptId, q.getId())
                        .orElseGet(() -> answerRepository.save(StudentAnswerEntity.builder()
                                .attemptId(attemptId)
                                .questionId(q.getId())
                                .build()));

                if (q.getQuestionType() == QuestionType.SHORT_ANSWER
                        || q.getQuestionType() == QuestionType.LONG_ANSWER
                        || q.getQuestionType() == QuestionType.FILE_UPLOAD) {
                    ans.setManualMarksAwarded(clamped);
                } else {
                    ans.setAutoMarksAwarded(clamped);
                }
                ans.setFinalMarks(clamped);
                ans = answerRepository.save(ans);

                QuestionFeedbackEntity fb = feedbackRepository.findByEvaluationIdAndQuestionId(evaluationId, q.getId())
                        .orElseGet(() -> QuestionFeedbackEntity.builder()
                                .evaluationId(evaluationId)
                                .questionId(q.getId())
                                .build());
                fb.setAnswerId(ans.getId());
                fb.setMarksAwarded(clamped);
                fb.setComment(gradeIn.comment());
                feedbackRepository.save(fb);
            }
        }

        // Recalculate auto + manual totals cleanly from persisted answers
        List<StudentAnswerEntity> allAnswers = answerRepository.findByAttemptIdOrderByIdAsc(attemptId);
        double autoTotal = 0.0;
        double manualTotal = 0.0;
        for (StudentAnswerEntity ans : allAnswers) {
            QuizQuestionEntity q = questionMap.get(ans.getQuestionId());
            if (q == null) continue;
            if (q.getQuestionType() == QuestionType.SHORT_ANSWER
                    || q.getQuestionType() == QuestionType.LONG_ANSWER
                    || q.getQuestionType() == QuestionType.FILE_UPLOAD) {
                manualTotal += ans.getManualMarksAwarded() != null ? ans.getManualMarksAwarded() : 0.0;
            } else {
                autoTotal += ans.getAutoMarksAwarded() != null ? ans.getAutoMarksAwarded() : 0.0;
            }
        }

        double obtained = autoTotal + manualTotal;
        double totalMarks = attempt.getTotalMarks() != null && attempt.getTotalMarks() > 0
                ? attempt.getTotalMarks()
                : questionMap.values().stream().mapToDouble(q -> q.getMarks() != null ? q.getMarks() : 1).sum();
        double percentage = totalMarks > 0 ? Math.round((obtained / totalMarks) * 10000.0) / 100.0 : 0.0;
        int passingMarks = quizManagementService.resolvePassingMarks(quiz);
        boolean passed = obtained >= passingMarks;

        boolean saveAsDraft = Boolean.TRUE.equals(req.saveAsDraft()) && !Boolean.TRUE.equals(req.publishImmediately());

        attempt.setAutoGradedMarks(autoTotal);
        attempt.setManualMarks(manualTotal);
        attempt.setObtainedMarks(obtained);
        attempt.setTotalMarks(totalMarks);
        attempt.setPercentage(percentage);
        attempt.setPassed(passed);
        attempt.setStatus(saveAsDraft ? AttemptStatus.UNDER_EVALUATION : AttemptStatus.EVALUATION_COMPLETED);
        attemptRepository.save(attempt);

        eval.setAutoMarks(autoTotal);
        eval.setManualMarks(manualTotal);
        eval.setTotalObtainedMarks(obtained);
        eval.setEvaluationStatus(saveAsDraft ? EvaluationStatus.DRAFT : EvaluationStatus.COMPLETED);
        if (!saveAsDraft) {
            eval.setEvaluatedAt(LocalDateTime.now());
        }
        evaluationRepository.save(eval);

        QuizResultEntity result = resultRepository.findByAttemptId(attemptId)
                .orElseGet(() -> QuizResultEntity.builder()
                        .attemptId(attemptId)
                        .quizId(quiz.getId())
                        .studentId(attempt.getStudentId())
                        .build());
        result.setObtainedMarks(obtained);
        result.setTotalMarks(totalMarks);
        result.setPercentage(percentage);
        result.setPassingMarks((double) passingMarks);
        result.setPassed(passed);
        if (result.getResultStatus() == null) {
            result.setResultStatus(ResultStatus.UNPUBLISHED);
        }
        resultRepository.save(result);

        auditLogService.log(actor, saveAsDraft ? "SAVE_EVALUATION_DRAFT" : "COMPLETE_EVALUATION",
                "QuizAttempt", String.valueOf(attemptId),
                "Evaluated attempt #" + attemptId + " obtained=" + obtained + "/" + totalMarks + " (" + percentage + "%)");

        if (Boolean.TRUE.equals(req.publishImmediately())) {
            return publishResult(attemptId, actor);
        }
        return quizAttemptService.buildAttemptView(attempt, quiz, true, true);
    }

    @Transactional
    public AttemptDetailResponse publishResult(Long attemptId, AuthenticatedUserPrincipal actor) {
        QuizAttemptEntity attempt = attemptRepository.findById(attemptId)
                .orElseThrow(() -> new ResourceNotFoundException("Attempt not found: " + attemptId));
        QuizEntity quiz = quizRepository.findById(attempt.getQuizId())
                .orElseThrow(() -> new ResourceNotFoundException("Quiz not found"));
        quizManagementService.enforceQuizManagePermission(quiz, actor);

        AssessmentPolicyEntity policy = policyService.getPolicy();
        if (Boolean.TRUE.equals(policy.getRequireAdminApprovalBeforePublish()) && actor.role() != Role.ADMIN) {
            throw new AccessDeniedException("Global policy requires an administrator to approve & publish results.");
        }

        if (attempt.getStatus() == AttemptStatus.IN_PROGRESS) {
            throw new IllegalStateException("Cannot publish an unsubmitted attempt.");
        }
        if (attempt.getStatus() == AttemptStatus.PENDING_TEACHER_EVALUATION
                || attempt.getStatus() == AttemptStatus.UNDER_EVALUATION) {
            throw new IllegalStateException("Please complete evaluation before publishing the final result.");
        }

        EvaluationRecordEntity eval = evaluationRepository.findByAttemptId(attemptId)
                .orElseGet(() -> EvaluationRecordEntity.builder()
                        .attemptId(attemptId)
                        .autoMarks(attempt.getAutoGradedMarks())
                        .manualMarks(attempt.getManualMarks())
                        .totalObtainedMarks(attempt.getObtainedMarks())
                        .build());
        eval.setEvaluationStatus(EvaluationStatus.PUBLISHED);
        eval.setApprovedAt(LocalDateTime.now());
        eval.setPublishedAt(LocalDateTime.now());
        if (eval.getEvaluatorId() == null) {
            eval.setEvaluatorId(actor.id());
            eval.setEvaluatorName(actor.fullName() != null ? actor.fullName() : actor.email());
        }
        evaluationRepository.save(eval);

        int passingMarks = quizManagementService.resolvePassingMarks(quiz);
        double totalMarks = attempt.getTotalMarks() != null ? attempt.getTotalMarks() : 0.0;
        double obtained = attempt.getObtainedMarks() != null ? attempt.getObtainedMarks() : 0.0;
        double percentage = totalMarks > 0 ? Math.round((obtained / totalMarks) * 10000.0) / 100.0 : 0.0;
        boolean passed = obtained >= passingMarks;

        attempt.setPercentage(percentage);
        attempt.setPassed(passed);
        attempt.setStatus(AttemptStatus.PUBLISHED);
        attemptRepository.save(attempt);

        QuizResultEntity result = resultRepository.findByAttemptId(attemptId)
                .orElseGet(() -> QuizResultEntity.builder()
                        .attemptId(attemptId)
                        .quizId(quiz.getId())
                        .studentId(attempt.getStudentId())
                        .build());
        result.setObtainedMarks(obtained);
        result.setTotalMarks(totalMarks);
        result.setPercentage(percentage);
        result.setPassingMarks((double) passingMarks);
        result.setPassed(passed);
        result.setResultStatus(ResultStatus.PUBLISHED);
        result.setPublishedAt(LocalDateTime.now());
        result.setPublishedById(actor.id());
        resultRepository.save(result);

        assignmentStudentRepository.findFirstByQuizIdAndStudentId(quiz.getId(), attempt.getStudentId())
                .ifPresent(link -> {
                    link.setSubmissionStatus("PUBLISHED");
                    assignmentStudentRepository.save(link);
                });

        notificationService.notify(
                attempt.getStudentId(),
                "Result Published: " + quiz.getTitle(),
                "Your result for '" + quiz.getTitle() + "' is now available (" + percentage + "% — "
                        + (passed ? "PASSED" : "FAILED") + ").",
                NotificationType.RESULT_PUBLISHED,
                "ATTEMPT",
                attempt.getId(),
                "/student/quiz/" + quiz.getId() + "?attemptId=" + attempt.getId()
        );

        auditLogService.log(actor, "PUBLISH_RESULT", "QuizResult", String.valueOf(result.getId()),
                "Published result for attempt #" + attemptId + " passed=" + passed);

        // Automated Certificate Issuance if all 5 conditions hold
        if (Boolean.TRUE.equals(policy.getAutoIssueCertificateOnPublish())
                && Boolean.TRUE.equals(quiz.getCertificateEnabled())
                && passed) {
            certificateService.issueCertificateForAttempt(attemptId, actor, false);
        }

        courseProgressService.syncCompletionForStudentQuizzes(attempt.getStudentId(), quiz.getId());

        return quizAttemptService.buildAttemptView(attempt, quiz, true, true);
    }

    private Set<Long> loadScopedQuizIds(AuthenticatedUserPrincipal actor) {
        List<QuizEntity> quizzes = actor.role() == Role.ADMIN
                ? quizRepository.findAll()
                : quizRepository.findByTeacherIdOrTeacherIdIsNullOrderByCreatedAtDesc(actor.id());
        return quizzes.stream().map(QuizEntity::getId).collect(Collectors.toSet());
    }

    private List<QuizAttemptEntity> loadScopedSubmittedAttempts(AuthenticatedUserPrincipal actor) {
        List<QuizAttemptEntity> raw;
        if (actor.role() == Role.ADMIN) {
            raw = attemptRepository.findAllByOrderByStartedAtDesc();
        } else {
            Set<Long> quizIds = loadScopedQuizIds(actor);
            if (quizIds.isEmpty()) return List.of();
            raw = attemptRepository.findByQuizIdInOrderByStartedAtDesc(quizIds);
        }
        return raw.stream().filter(a -> a.getStatus() != AttemptStatus.IN_PROGRESS).toList();
    }
}
