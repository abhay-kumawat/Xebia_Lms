package com.abhay.lms.controller;

import com.abhay.lms.dto.assessment.AssessmentDtos.*;
import com.abhay.lms.entity.learning.IssuedCertificateEntity;
import com.abhay.lms.response.ApiResponse;
import com.abhay.lms.security.AuthenticatedUserPrincipal;
import com.abhay.lms.service.*;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/teacher")
@PreAuthorize("hasAnyRole('TEACHER', 'ADMIN')")
public class TeacherQuizController {

    private final QuizManagementService quizService;
    private final QuizAssignmentService assignmentService;
    private final TeacherEvaluationService evaluationService;
    private final CertificateService certificateService;

    public TeacherQuizController(
            QuizManagementService quizService,
            QuizAssignmentService assignmentService,
            TeacherEvaluationService evaluationService,
            CertificateService certificateService
    ) {
        this.quizService = quizService;
        this.assignmentService = assignmentService;
        this.evaluationService = evaluationService;
        this.certificateService = certificateService;
    }

    @GetMapping("/quizzes")
    public ResponseEntity<ApiResponse> listQuizzes(Authentication auth) {
        List<QuizSummaryResponse> quizzes = quizService.listQuizzesForTeacher(principal(auth));
        return ResponseEntity.ok(new ApiResponse("Teacher quizzes retrieved", quizzes));
    }

    @GetMapping("/quizzes/{quizId}")
    public ResponseEntity<ApiResponse> getQuiz(@PathVariable Long quizId, Authentication auth) {
        return ResponseEntity.ok(new ApiResponse("Quiz details retrieved", quizService.getQuizForEditor(quizId, principal(auth))));
    }

    @PostMapping("/quizzes")
    public ResponseEntity<ApiResponse> createQuiz(@Valid @RequestBody QuizUpsertRequest req, Authentication auth) {
        QuizDetailResponse created = quizService.createQuiz(req, principal(auth));
        return ResponseEntity.status(HttpStatus.CREATED).body(new ApiResponse("Quiz created successfully", created));
    }

    @PutMapping("/quizzes/{quizId}")
    public ResponseEntity<ApiResponse> updateQuiz(
            @PathVariable Long quizId,
            @Valid @RequestBody QuizUpsertRequest req,
            Authentication auth
    ) {
        return ResponseEntity.ok(new ApiResponse("Quiz updated successfully", quizService.updateQuiz(quizId, req, principal(auth))));
    }

    @PostMapping("/quizzes/{quizId}/publish")
    public ResponseEntity<ApiResponse> publishQuiz(@PathVariable Long quizId, Authentication auth) {
        return ResponseEntity.ok(new ApiResponse("Quiz published successfully", quizService.publishQuiz(quizId, principal(auth))));
    }

    @PostMapping("/quizzes/{quizId}/duplicate")
    public ResponseEntity<ApiResponse> duplicateQuiz(@PathVariable Long quizId, Authentication auth) {
        QuizDetailResponse copy = quizService.duplicateQuiz(quizId, principal(auth));
        return ResponseEntity.status(HttpStatus.CREATED).body(new ApiResponse("Quiz duplicated successfully", copy));
    }

    @DeleteMapping("/quizzes/{quizId}")
    public ResponseEntity<ApiResponse> deleteQuiz(@PathVariable Long quizId, Authentication auth) {
        quizService.deleteQuiz(quizId, principal(auth));
        return ResponseEntity.ok(new ApiResponse("Quiz deleted successfully", null));
    }

    @PostMapping("/quizzes/{quizId}/assign")
    public ResponseEntity<ApiResponse> assignQuiz(
            @PathVariable Long quizId,
            @Valid @RequestBody AssignQuizRequest req,
            Authentication auth
    ) {
        Map<String, Object> result = assignmentService.assignQuiz(quizId, req, principal(auth));
        return ResponseEntity.ok(new ApiResponse("Quiz assigned successfully", result));
    }

    @GetMapping("/assignments")
    public ResponseEntity<ApiResponse> listAssignments(Authentication auth) {
        return ResponseEntity.ok(new ApiResponse("Assignments retrieved", assignmentService.listAssignmentsForTeacher(principal(auth))));
    }

    @GetMapping("/students/directory")
    public ResponseEntity<ApiResponse> listActiveStudents() {
        return ResponseEntity.ok(new ApiResponse("Active students retrieved", assignmentService.listActiveStudentsForAssignment()));
    }

    @GetMapping("/groups")
    public ResponseEntity<ApiResponse> listGroups(Authentication auth) {
        return ResponseEntity.ok(new ApiResponse("Student groups retrieved", assignmentService.listGroups(principal(auth))));
    }

    @PostMapping("/groups")
    public ResponseEntity<ApiResponse> createGroup(@Valid @RequestBody StudentGroupCreateRequest req, Authentication auth) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(new ApiResponse("Student group created", assignmentService.createGroup(req, principal(auth))));
    }

    @GetMapping("/evaluations/stats")
    public ResponseEntity<ApiResponse> getEvaluationStats(Authentication auth) {
        return ResponseEntity.ok(new ApiResponse("Evaluation stats retrieved", evaluationService.getDashboardStats(principal(auth))));
    }

    @GetMapping("/evaluations/submissions")
    public ResponseEntity<ApiResponse> listSubmissions(
            @RequestParam(required = false) Long quizId,
            @RequestParam(required = false) String status,
            Authentication auth
    ) {
        return ResponseEntity.ok(new ApiResponse("Submissions retrieved",
                evaluationService.listSubmissions(quizId, status, principal(auth))));
    }

    @GetMapping("/evaluations/submissions/{attemptId}")
    public ResponseEntity<ApiResponse> getSubmissionDetail(@PathVariable Long attemptId, Authentication auth) {
        return ResponseEntity.ok(new ApiResponse("Submission details retrieved",
                evaluationService.getSubmissionDetail(attemptId, principal(auth))));
    }

    @PostMapping("/evaluations/submissions/{attemptId}")
    public ResponseEntity<ApiResponse> evaluateSubmission(
            @PathVariable Long attemptId,
            @RequestBody EvaluateSubmissionRequest req,
            Authentication auth
    ) {
        return ResponseEntity.ok(new ApiResponse("Evaluation saved successfully",
                evaluationService.evaluateSubmission(attemptId, req, principal(auth))));
    }

    @PostMapping("/evaluations/submissions/{attemptId}/publish")
    public ResponseEntity<ApiResponse> publishResult(@PathVariable Long attemptId, Authentication auth) {
        return ResponseEntity.ok(new ApiResponse("Results published successfully",
                evaluationService.publishResult(attemptId, principal(auth))));
    }

    @PostMapping("/evaluations/submissions/{attemptId}/issue-certificate")
    public ResponseEntity<ApiResponse> issueCertificate(@PathVariable Long attemptId, Authentication auth) {
        IssuedCertificateEntity cert = certificateService.issueCertificateForAttempt(attemptId, principal(auth), false);
        return ResponseEntity.ok(new ApiResponse("Certificate issued successfully", Map.of(
                "certificateId", cert.getCertificateId(),
                "status", cert.getStatus()
        )));
    }

    private AuthenticatedUserPrincipal principal(Authentication auth) {
        return (AuthenticatedUserPrincipal) auth.getPrincipal();
    }
}
