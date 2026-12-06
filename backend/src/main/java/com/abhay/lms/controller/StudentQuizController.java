package com.abhay.lms.controller;

import com.abhay.lms.dto.assessment.AssessmentDtos.*;
import com.abhay.lms.entity.learning.AttemptStatus;
import com.abhay.lms.entity.learning.QuizAttemptEntity;
import com.abhay.lms.repository.QuizAttemptRepository;
import com.abhay.lms.response.ApiResponse;
import com.abhay.lms.security.AuthenticatedUserPrincipal;
import com.abhay.lms.service.CertificateService;
import com.abhay.lms.service.CloudinaryService;
import com.abhay.lms.service.QuizAttemptService;
import jakarta.validation.Valid;
import org.springframework.http.*;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;

@RestController
@RequestMapping("/api/student")
@PreAuthorize("hasAnyRole('STUDENT', 'ADMIN')")
public class StudentQuizController {

    private final QuizAttemptService attemptService;
    private final CertificateService certificateService;
    private final QuizAttemptRepository attemptRepository;
    private final CloudinaryService cloudinaryService;

    public StudentQuizController(
            QuizAttemptService attemptService,
            CertificateService certificateService,
            QuizAttemptRepository attemptRepository,
            CloudinaryService cloudinaryService
    ) {
        this.attemptService = attemptService;
        this.certificateService = certificateService;
        this.attemptRepository = attemptRepository;
        this.cloudinaryService = cloudinaryService;
    }

    @GetMapping("/quizzes")
    public ResponseEntity<ApiResponse> listMyQuizzes(Authentication auth) {
        List<StudentAssignedQuizCard> cards = attemptService.listAssignedQuizzesForStudent(principal(auth));
        return ResponseEntity.ok(new ApiResponse("Assigned quizzes retrieved", cards));
    }

    @PostMapping("/quizzes/{quizId}/start")
    public ResponseEntity<ApiResponse> startOrResume(@PathVariable Long quizId, Authentication auth) {
        AttemptDetailResponse view = attemptService.startOrResumeAttempt(quizId, principal(auth));
        return ResponseEntity.ok(new ApiResponse("Quiz session active", view));
    }

    @PutMapping("/attempts/{attemptId}/answers")
    public ResponseEntity<ApiResponse> saveAnswer(
            @PathVariable Long attemptId,
            @Valid @RequestBody SaveAnswerRequest req,
            Authentication auth
    ) {
        return ResponseEntity.ok(new ApiResponse("Answer saved", attemptService.autoSaveAnswer(attemptId, req, principal(auth))));
    }

    @PostMapping("/attempts/{attemptId}/upload")
    public ResponseEntity<ApiResponse> uploadAnswerFile(
            @PathVariable Long attemptId,
            @RequestParam("file") MultipartFile file,
            Authentication auth
    ) {
        AuthenticatedUserPrincipal student = principal(auth);
        QuizAttemptEntity attempt = attemptRepository.findById(attemptId)
                .orElseThrow(() -> new IllegalArgumentException("Attempt not found: " + attemptId));
        if (!attempt.getStudentId().equals(student.id())) {
            throw new AccessDeniedException("You cannot upload files to another student's attempt.");
        }
        if (Boolean.TRUE.equals(attempt.getLocked()) || attempt.getStatus() != AttemptStatus.IN_PROGRESS) {
            throw new IllegalStateException("Attempt is locked.");
        }
        if (file.isEmpty()) {
            return ResponseEntity.badRequest().body(new ApiResponse("Uploaded file is empty", null));
        }

        try {
            if (cloudinaryService != null && cloudinaryService.isConfigured()) {
                Map<String, Object> uploaded = cloudinaryService.uploadFile(file);
                if (uploaded != null && uploaded.containsKey("secure_url")) {
                    return ResponseEntity.ok(new ApiResponse("Answer file uploaded", Map.of(
                            "url", uploaded.get("secure_url"),
                            "fileName", Objects.requireNonNullElse(file.getOriginalFilename(), "attachment")
                    )));
                }
            }
            Path dir = Paths.get("uploads", "student-answers");
            Files.createDirectories(dir);
            String cleanName = UUID.randomUUID() + "_" + Objects.requireNonNullElse(file.getOriginalFilename(), "file").replaceAll("[^a-zA-Z0-9._-]", "_");
            Path target = dir.resolve(cleanName);
            Files.write(target, file.getBytes());
            return ResponseEntity.ok(new ApiResponse("Answer file uploaded", Map.of(
                    "url", "/uploads/student-answers/" + cleanName,
                    "fileName", Objects.requireNonNullElse(file.getOriginalFilename(), cleanName)
            )));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(new ApiResponse("File upload failed: " + e.getMessage(), null));
        }
    }

    @PostMapping("/attempts/{attemptId}/submit")
    public ResponseEntity<ApiResponse> submitAttempt(
            @PathVariable Long attemptId,
            @RequestBody(required = false) SubmitAttemptRequest req,
            Authentication auth
    ) {
        AttemptDetailResponse result = attemptService.submitAttempt(attemptId, req, principal(auth));
        return ResponseEntity.ok(new ApiResponse("Quiz submitted successfully", result));
    }

    @GetMapping("/attempts/{attemptId}")
    public ResponseEntity<ApiResponse> getAttempt(@PathVariable Long attemptId, Authentication auth) {
        return ResponseEntity.ok(new ApiResponse("Attempt details retrieved",
                attemptService.getAttemptForStudent(attemptId, principal(auth))));
    }

    @GetMapping("/certificates")
    public ResponseEntity<ApiResponse> listMyCertificates(Authentication auth) {
        AuthenticatedUserPrincipal student = principal(auth);
        List<StudentCertificateCard> certs = certificateService.getCertificatesForStudent(student.id());
        List<StudentAssignedQuizCard> quizzes = attemptService.listAssignedQuizzesForStudent(student);

        long completedAssessments = quizzes.stream().filter(q -> q.attemptsUsed() > 0).count();
        long passedAssessments = quizzes.stream().filter(q -> Boolean.TRUE.equals(q.resultPublished()) && Boolean.TRUE.equals(q.passed())).count();
        long pendingResults = quizzes.stream().filter(q -> q.attemptsUsed() > 0 && !Boolean.TRUE.equals(q.resultPublished())).count();

        return ResponseEntity.ok(new ApiResponse("Student certificates retrieved", Map.of(
                "certificates", certs,
                "stats", Map.of(
                        "totalCertificates", certs.size(),
                        "completedAssessments", completedAssessments,
                        "passedAssessments", passedAssessments,
                        "pendingResults", pendingResults
                )
        )));
    }

    @GetMapping("/certificates/{certificateId}/pdf")
    public ResponseEntity<byte[]> downloadCertificatePdf(@PathVariable String certificateId, Authentication auth) {
        byte[] pdfBytes = certificateService.generateCertificatePdf(certificateId, principal(auth));
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_PDF);
        headers.setContentDisposition(ContentDisposition.attachment()
                .filename("Xebia-Certificate-" + certificateId + ".pdf")
                .build());
        return new ResponseEntity<>(pdfBytes, headers, HttpStatus.OK);
    }

    private AuthenticatedUserPrincipal principal(Authentication auth) {
        return (AuthenticatedUserPrincipal) auth.getPrincipal();
    }
}
