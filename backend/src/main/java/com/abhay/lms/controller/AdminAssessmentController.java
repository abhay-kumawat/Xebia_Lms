package com.abhay.lms.controller;

import com.abhay.lms.dto.assessment.AssessmentDtos.*;
import com.abhay.lms.entity.learning.IssuedCertificateEntity;
import com.abhay.lms.response.ApiResponse;
import com.abhay.lms.security.AuthenticatedUserPrincipal;
import com.abhay.lms.service.*;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminAssessmentController {

    private final QuizManagementService quizService;
    private final QuizAssignmentService assignmentService;
    private final TeacherEvaluationService evaluationService;
    private final CertificateService certificateService;
    private final AssessmentPolicyService policyService;
    private final AuditLogService auditLogService;

    public AdminAssessmentController(
            QuizManagementService quizService,
            QuizAssignmentService assignmentService,
            TeacherEvaluationService evaluationService,
            CertificateService certificateService,
            AssessmentPolicyService policyService,
            AuditLogService auditLogService
    ) {
        this.quizService = quizService;
        this.assignmentService = assignmentService;
        this.evaluationService = evaluationService;
        this.certificateService = certificateService;
        this.policyService = policyService;
        this.auditLogService = auditLogService;
    }

    @GetMapping("/assessments/quizzes")
    public ResponseEntity<ApiResponse> listAllQuizzes() {
        return ResponseEntity.ok(new ApiResponse("All quizzes retrieved", quizService.listAllQuizzesForAdmin()));
    }

    @GetMapping("/assessments/assignments")
    public ResponseEntity<ApiResponse> listAllAssignments(Authentication auth) {
        return ResponseEntity.ok(new ApiResponse("All assignments retrieved",
                assignmentService.listAssignmentsForTeacher((AuthenticatedUserPrincipal) auth.getPrincipal())));
    }

    @GetMapping("/assessments/submissions")
    public ResponseEntity<ApiResponse> listAllSubmissions(
            @RequestParam(required = false) Long quizId,
            @RequestParam(required = false) String status,
            Authentication auth
    ) {
        return ResponseEntity.ok(new ApiResponse("All submissions retrieved",
                evaluationService.listSubmissions(quizId, status, (AuthenticatedUserPrincipal) auth.getPrincipal())));
    }

    @GetMapping("/assessments/stats")
    public ResponseEntity<ApiResponse> getAdminAssessmentStats(Authentication auth) {
        AuthenticatedUserPrincipal actor = (AuthenticatedUserPrincipal) auth.getPrincipal();
        return ResponseEntity.ok(new ApiResponse("Admin assessment stats retrieved", Map.of(
                "evaluations", evaluationService.getDashboardStats(actor),
                "certificates", certificateService.getCertificateStats()
        )));
    }

    @GetMapping("/certificates")
    public ResponseEntity<ApiResponse> listCertificates() {
        return ResponseEntity.ok(new ApiResponse("Issued certificates retrieved", certificateService.listAllCertificates()));
    }

    @PostMapping("/certificates/{certificateId}/revoke")
    public ResponseEntity<ApiResponse> revokeCertificate(
            @PathVariable String certificateId,
            @Valid @RequestBody RevokeCertificateRequest req,
            Authentication auth
    ) {
        IssuedCertificateEntity revoked = certificateService.revokeCertificate(
                certificateId, req.reason(), (AuthenticatedUserPrincipal) auth.getPrincipal());
        return ResponseEntity.ok(new ApiResponse("Certificate revoked", revoked));
    }

    @PostMapping("/certificates/{certificateId}/reissue")
    public ResponseEntity<ApiResponse> reissueCertificate(
            @PathVariable String certificateId,
            Authentication auth
    ) {
        IssuedCertificateEntity reissued = certificateService.reissueCertificate(
                certificateId, (AuthenticatedUserPrincipal) auth.getPrincipal());
        return ResponseEntity.ok(new ApiResponse("Certificate reissued", reissued));
    }

    @GetMapping("/certificate-templates")
    public ResponseEntity<ApiResponse> listTemplates() {
        return ResponseEntity.ok(new ApiResponse("Certificate templates retrieved", policyService.listTemplates()));
    }

    @PostMapping("/certificate-templates")
    public ResponseEntity<ApiResponse> createTemplate(@Valid @RequestBody CertificateTemplateRequest req, Authentication auth) {
        return ResponseEntity.ok(new ApiResponse("Template created",
                policyService.createOrUpdateTemplate(null, req, (AuthenticatedUserPrincipal) auth.getPrincipal())));
    }

    @PutMapping("/certificate-templates/{id}")
    public ResponseEntity<ApiResponse> updateTemplate(
            @PathVariable Long id,
            @Valid @RequestBody CertificateTemplateRequest req,
            Authentication auth
    ) {
        return ResponseEntity.ok(new ApiResponse("Template updated",
                policyService.createOrUpdateTemplate(id, req, (AuthenticatedUserPrincipal) auth.getPrincipal())));
    }

    @GetMapping("/policies")
    public ResponseEntity<ApiResponse> getPolicies() {
        return ResponseEntity.ok(new ApiResponse("Assessment policies retrieved", policyService.getPolicy()));
    }

    @PutMapping("/policies")
    public ResponseEntity<ApiResponse> updatePolicies(@RequestBody AssessmentPolicyRequest req, Authentication auth) {
        return ResponseEntity.ok(new ApiResponse("Assessment policies updated",
                policyService.updatePolicy(req, (AuthenticatedUserPrincipal) auth.getPrincipal())));
    }

    @GetMapping("/audit-logs")
    public ResponseEntity<ApiResponse> getAuditLogs(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "25") int size
    ) {
        return ResponseEntity.ok(new ApiResponse("Audit logs retrieved", auditLogService.listLogs(page, size)));
    }
}
