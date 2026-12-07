package com.abhay.lms.controller;

import com.abhay.lms.dto.intelligence.IntelligenceDtos.*;
import com.abhay.lms.response.ApiResponse;
import com.abhay.lms.security.AuthenticatedUserPrincipal;
import com.abhay.lms.service.LearningIntelligenceService;
import org.springframework.http.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class LearningIntelligenceController {

    private final LearningIntelligenceService intelligenceService;

    public LearningIntelligenceController(LearningIntelligenceService intelligenceService) {
        this.intelligenceService = intelligenceService;
    }

    // ── Student Portal Endpoints ──────────────────────────────────────────────

    @GetMapping("/student/intelligence/overview")
    @PreAuthorize("hasAnyRole('STUDENT', 'ADMIN')")
    public ResponseEntity<ApiResponse> getStudentOverview(Authentication auth) {
        AuthenticatedUserPrincipal actor = principal(auth);
        return ResponseEntity.ok(new ApiResponse("Student learning intelligence generated",
                intelligenceService.getStudentIntelligence(actor.id(), actor)));
    }

    @GetMapping("/student/intelligence/learning-path")
    @PreAuthorize("hasAnyRole('STUDENT', 'ADMIN')")
    public ResponseEntity<ApiResponse> getStudentLearningPath(Authentication auth) {
        AuthenticatedUserPrincipal actor = principal(auth);
        StudentLearningIntelligenceResponse overview = intelligenceService.getStudentIntelligence(actor.id(), actor);
        return ResponseEntity.ok(new ApiResponse("Personalized learning path loaded", overview.personalizedPath()));
    }

    @GetMapping("/student/intelligence/skill-passport")
    @PreAuthorize("hasAnyRole('STUDENT', 'ADMIN')")
    public ResponseEntity<ApiResponse> getStudentSkillPassport(Authentication auth) {
        AuthenticatedUserPrincipal actor = principal(auth);
        return ResponseEntity.ok(new ApiResponse("Smart Skill Passport loaded",
                intelligenceService.getSkillPassport(actor.id(), actor)));
    }

    @GetMapping("/student/intelligence/skill-passport/pdf")
    @PreAuthorize("hasAnyRole('STUDENT', 'ADMIN')")
    public ResponseEntity<byte[]> downloadMySkillPassportPdf(Authentication auth) {
        AuthenticatedUserPrincipal actor = principal(auth);
        byte[] pdf = intelligenceService.generateSkillPassportPdf(actor.id(), actor);
        return buildPdfResponse(pdf, "Xebia-Skill-Passport-" + actor.id() + ".pdf");
    }

    // ── Teacher Portal Endpoints ──────────────────────────────────────────────

    @GetMapping("/teacher/intelligence/dashboard")
    @PreAuthorize("hasAnyRole('TEACHER', 'ADMIN')")
    public ResponseEntity<ApiResponse> getTeacherDashboard(Authentication auth) {
        return ResponseEntity.ok(new ApiResponse("Teacher intelligence dashboard loaded",
                intelligenceService.getInstructorOrAdminIntelligence(principal(auth), false)));
    }

    @GetMapping("/teacher/intelligence/students/{studentId}")
    @PreAuthorize("hasAnyRole('TEACHER', 'ADMIN')")
    public ResponseEntity<ApiResponse> getStudentReportForTeacher(
            @PathVariable Long studentId,
            Authentication auth
    ) {
        return ResponseEntity.ok(new ApiResponse("Student progress report retrieved",
                intelligenceService.getStudentIntelligence(studentId, principal(auth))));
    }

    @GetMapping("/teacher/intelligence/students/{studentId}/skill-passport")
    @PreAuthorize("hasAnyRole('TEACHER', 'ADMIN')")
    public ResponseEntity<ApiResponse> getStudentSkillPassportForTeacher(
            @PathVariable Long studentId,
            Authentication auth
    ) {
        return ResponseEntity.ok(new ApiResponse("Student Skill Passport retrieved",
                intelligenceService.getSkillPassport(studentId, principal(auth))));
    }

    @GetMapping("/teacher/intelligence/students/{studentId}/skill-passport/pdf")
    @PreAuthorize("hasAnyRole('TEACHER', 'ADMIN')")
    public ResponseEntity<byte[]> downloadStudentSkillPassportForTeacher(
            @PathVariable Long studentId,
            Authentication auth
    ) {
        byte[] pdf = intelligenceService.generateSkillPassportPdf(studentId, principal(auth));
        return buildPdfResponse(pdf, "Xebia-Skill-Passport-" + studentId + ".pdf");
    }

    // ── Admin Portal Endpoints ────────────────────────────────────────────────

    @GetMapping("/admin/intelligence/overview")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse> getAdminOverview(Authentication auth) {
        return ResponseEntity.ok(new ApiResponse("Platform learning intelligence loaded",
                intelligenceService.getInstructorOrAdminIntelligence(principal(auth), true)));
    }

    @GetMapping("/admin/intelligence/students/{studentId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse> getStudentReportForAdmin(
            @PathVariable Long studentId,
            Authentication auth
    ) {
        return ResponseEntity.ok(new ApiResponse("Student progress report retrieved",
                intelligenceService.getStudentIntelligence(studentId, principal(auth))));
    }

    @GetMapping("/admin/intelligence/students/{studentId}/skill-passport/pdf")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<byte[]> downloadStudentSkillPassportForAdmin(
            @PathVariable Long studentId,
            Authentication auth
    ) {
        byte[] pdf = intelligenceService.generateSkillPassportPdf(studentId, principal(auth));
        return buildPdfResponse(pdf, "Xebia-Skill-Passport-" + studentId + ".pdf");
    }

    private ResponseEntity<byte[]> buildPdfResponse(byte[] pdf, String filename) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_PDF);
        headers.setContentDisposition(ContentDisposition.attachment().filename(filename).build());
        return new ResponseEntity<>(pdf, headers, HttpStatus.OK);
    }

    private AuthenticatedUserPrincipal principal(Authentication auth) {
        return (AuthenticatedUserPrincipal) auth.getPrincipal();
    }
}
