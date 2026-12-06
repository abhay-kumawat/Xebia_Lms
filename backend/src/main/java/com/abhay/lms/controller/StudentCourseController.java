package com.abhay.lms.controller;

import com.abhay.lms.dto.course.CoursePlatformDtos.*;
import com.abhay.lms.response.ApiResponse;
import com.abhay.lms.security.AuthenticatedUserPrincipal;
import com.abhay.lms.service.CourseEnrollmentService;
import com.abhay.lms.service.CourseProgressService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/student/courses")
@PreAuthorize("hasAnyRole('STUDENT', 'ADMIN')")
public class StudentCourseController {

    private final CourseProgressService progressService;
    private final CourseEnrollmentService enrollmentService;

    public StudentCourseController(
            CourseProgressService progressService,
            CourseEnrollmentService enrollmentService
    ) {
        this.progressService = progressService;
        this.enrollmentService = enrollmentService;
    }

    @GetMapping("/catalog")
    public ResponseEntity<ApiResponse> getCatalog(
            @RequestParam(value = "search", required = false) String search,
            @RequestParam(value = "categoryId", required = false) Long categoryId,
            @RequestParam(value = "level", required = false) String level,
            Authentication auth
    ) {
        return ResponseEntity.ok(new ApiResponse("Course catalog loaded",
                progressService.getCatalogCourses(principal(auth), search, categoryId, level)));
    }

    @GetMapping("/my")
    public ResponseEntity<ApiResponse> getMyCourses(Authentication auth) {
        return ResponseEntity.ok(new ApiResponse("Enrolled courses retrieved",
                progressService.getMyEnrolledCourses(principal(auth))));
    }

    @GetMapping("/{courseId}")
    public ResponseEntity<ApiResponse> getCourseDetails(@PathVariable Long courseId, Authentication auth) {
        return ResponseEntity.ok(new ApiResponse("Course details retrieved",
                progressService.getStudentCourseDetails(courseId, principal(auth))));
    }

    @PostMapping("/{courseId}/enroll")
    public ResponseEntity<ApiResponse> enrollOrRequest(
            @PathVariable Long courseId,
            @RequestBody(required = false) StudentSelfEnrollRequest req,
            Authentication auth
    ) {
        return ResponseEntity.ok(new ApiResponse("Enrollment processed",
                enrollmentService.studentEnrollOrRequest(courseId, req, principal(auth))));
    }

    @GetMapping("/{courseId}/learn")
    public ResponseEntity<ApiResponse> getLearningPlayer(@PathVariable Long courseId, Authentication auth) {
        return ResponseEntity.ok(new ApiResponse("Learning player loaded",
                progressService.getLearningPlayer(courseId, principal(auth))));
    }

    @PostMapping("/{courseId}/lessons/{lessonId}/progress")
    public ResponseEntity<ApiResponse> updateLessonProgress(
            @PathVariable Long courseId,
            @PathVariable Long lessonId,
            @RequestBody LessonProgressUpdateRequest req,
            Authentication auth
    ) {
        return ResponseEntity.ok(new ApiResponse("Lesson progress saved",
                progressService.updateLessonProgress(courseId, lessonId, req, principal(auth))));
    }

    private AuthenticatedUserPrincipal principal(Authentication auth) {
        return (AuthenticatedUserPrincipal) auth.getPrincipal();
    }
}
