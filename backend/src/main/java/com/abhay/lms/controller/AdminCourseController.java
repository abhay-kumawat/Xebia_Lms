package com.abhay.lms.controller;

import com.abhay.lms.dto.course.CoursePlatformDtos.*;
import com.abhay.lms.response.ApiResponse;
import com.abhay.lms.security.AuthenticatedUserPrincipal;
import com.abhay.lms.service.AdminCourseService;
import com.abhay.lms.service.CourseEnrollmentService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/courses-governance")
@PreAuthorize("hasRole('ADMIN')")
public class AdminCourseController {

    private final AdminCourseService adminCourseService;
    private final CourseEnrollmentService enrollmentService;

    public AdminCourseController(
            AdminCourseService adminCourseService,
            CourseEnrollmentService enrollmentService
    ) {
        this.adminCourseService = adminCourseService;
        this.enrollmentService = enrollmentService;
    }

    @GetMapping("/overview")
    public ResponseEntity<ApiResponse> getOverview(Authentication auth) {
        return ResponseEntity.ok(new ApiResponse("Admin course governance overview loaded",
                adminCourseService.getAdminOverview(principal(auth))));
    }

    @PostMapping("/{courseId}/approve")
    public ResponseEntity<ApiResponse> approveCourse(@PathVariable Long courseId, Authentication auth) {
        return ResponseEntity.ok(new ApiResponse("Course approved and published",
                adminCourseService.approveCourse(courseId, principal(auth))));
    }

    @PostMapping("/{courseId}/reject")
    public ResponseEntity<ApiResponse> rejectCourse(
            @PathVariable Long courseId,
            @Valid @RequestBody AdminCourseRejectRequest req,
            Authentication auth
    ) {
        return ResponseEntity.ok(new ApiResponse("Course rejected",
                adminCourseService.rejectCourse(courseId, req.reason(), principal(auth))));
    }

    @PostMapping("/{courseId}/activate")
    public ResponseEntity<ApiResponse> activateCourse(@PathVariable Long courseId, Authentication auth) {
        return ResponseEntity.ok(new ApiResponse("Course activated",
                adminCourseService.toggleActive(courseId, true, principal(auth))));
    }

    @PostMapping("/{courseId}/deactivate")
    public ResponseEntity<ApiResponse> deactivateCourse(@PathVariable Long courseId, Authentication auth) {
        return ResponseEntity.ok(new ApiResponse("Course deactivated",
                adminCourseService.toggleActive(courseId, false, principal(auth))));
    }

    @PostMapping("/{courseId}/archive")
    public ResponseEntity<ApiResponse> archiveCourse(@PathVariable Long courseId, Authentication auth) {
        return ResponseEntity.ok(new ApiResponse("Course archived",
                adminCourseService.archiveCourse(courseId, principal(auth))));
    }

    @PutMapping("/policy")
    public ResponseEntity<ApiResponse> updateCoursePolicy(
            @RequestBody AdminCoursePolicyRequest req,
            Authentication auth
    ) {
        boolean updated = adminCourseService.updateCourseApprovalPolicy(
                Boolean.TRUE.equals(req.requireAdminApprovalForCourse()), principal(auth));
        return ResponseEntity.ok(new ApiResponse("Course governance policy updated", updated));
    }

    @GetMapping("/{courseId}/enrollments")
    public ResponseEntity<ApiResponse> getCourseEnrollments(@PathVariable Long courseId, Authentication auth) {
        return ResponseEntity.ok(new ApiResponse("Enrollments retrieved",
                enrollmentService.listCourseEnrollments(courseId, principal(auth))));
    }

    @PostMapping("/{courseId}/enrollments/students")
    public ResponseEntity<ApiResponse> enrollStudents(
            @PathVariable Long courseId,
            @Valid @RequestBody EnrollSelectedStudentsRequest req,
            Authentication auth
    ) {
        return ResponseEntity.ok(new ApiResponse("Students enrolled",
                enrollmentService.enrollSelectedStudents(courseId, req, principal(auth))));
    }

    @DeleteMapping("/{courseId}/enrollments/{enrollmentId}")
    public ResponseEntity<ApiResponse> removeEnrollment(
            @PathVariable Long courseId,
            @PathVariable Long enrollmentId,
            Authentication auth
    ) {
        enrollmentService.removeEnrollment(courseId, enrollmentId, principal(auth));
        return ResponseEntity.ok(new ApiResponse("Enrollment removed", null));
    }

    private AuthenticatedUserPrincipal principal(Authentication auth) {
        return (AuthenticatedUserPrincipal) auth.getPrincipal();
    }
}
