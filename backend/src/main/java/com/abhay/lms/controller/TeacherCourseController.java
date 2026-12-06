package com.abhay.lms.controller;

import com.abhay.lms.dto.course.CoursePlatformDtos.*;
import com.abhay.lms.entity.auth.Role;
import com.abhay.lms.repository.UserRepository;
import com.abhay.lms.response.ApiResponse;
import com.abhay.lms.security.AuthenticatedUserPrincipal;
import com.abhay.lms.service.*;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/teacher/courses")
@PreAuthorize("hasAnyRole('TEACHER', 'ADMIN')")
public class TeacherCourseController {

    private final CourseManagementService courseService;
    private final CourseEnrollmentService enrollmentService;
    private final CourseAnalyticsService analyticsService;
    private final UserRepository userRepository;

    public TeacherCourseController(
            CourseManagementService courseService,
            CourseEnrollmentService enrollmentService,
            CourseAnalyticsService analyticsService,
            UserRepository userRepository
    ) {
        this.courseService = courseService;
        this.enrollmentService = enrollmentService;
        this.analyticsService = analyticsService;
        this.userRepository = userRepository;
    }

    @GetMapping
    public ResponseEntity<ApiResponse> listCourses(
            @RequestParam(value = "status", required = false) String status,
            Authentication auth
    ) {
        return ResponseEntity.ok(new ApiResponse("Teacher courses retrieved",
                courseService.listTeacherCourses(principal(auth), status)));
    }

    @GetMapping("/analytics")
    public ResponseEntity<ApiResponse> getCourseAnalytics(Authentication auth) {
        return ResponseEntity.ok(new ApiResponse("Course analytics retrieved",
                analyticsService.getCourseAnalytics(principal(auth), false)));
    }

    @GetMapping("/students-directory")
    public ResponseEntity<ApiResponse> listAvailableStudents() {
        List<Map<String, Object>> students = userRepository.findByRoleOrderByCreatedAtDesc(Role.STUDENT).stream()
                .map(u -> {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("id", u.getId());
                    m.put("fullName", u.getFullName());
                    m.put("email", u.getEmail());
                    m.put("accountStatus", u.getAccountStatus());
                    return m;
                })
                .toList();
        return ResponseEntity.ok(new ApiResponse("Students retrieved", students));
    }

    @GetMapping("/{courseId}")
    public ResponseEntity<ApiResponse> getCourseDetail(@PathVariable Long courseId, Authentication auth) {
        return ResponseEntity.ok(new ApiResponse("Course details retrieved",
                courseService.getCourseDetailForAuthor(courseId, principal(auth))));
    }

    @PostMapping
    public ResponseEntity<ApiResponse> createCourse(@Valid @RequestBody CourseUpsertRequest req, Authentication auth) {
        CourseDetailDto created = courseService.createCourse(req, principal(auth));
        return ResponseEntity.status(HttpStatus.CREATED).body(new ApiResponse("Course draft created", created));
    }

    @PutMapping("/{courseId}")
    public ResponseEntity<ApiResponse> updateCourse(
            @PathVariable Long courseId,
            @Valid @RequestBody CourseUpsertRequest req,
            Authentication auth
    ) {
        return ResponseEntity.ok(new ApiResponse("Course updated",
                courseService.updateCourse(courseId, req, principal(auth))));
    }

    @PutMapping("/{courseId}/settings")
    public ResponseEntity<ApiResponse> updateSettings(
            @PathVariable Long courseId,
            @RequestBody CourseSettingsRequest req,
            Authentication auth
    ) {
        return ResponseEntity.ok(new ApiResponse("Course settings updated",
                courseService.updateSettings(courseId, req, principal(auth))));
    }

    @PostMapping("/{courseId}/publish")
    public ResponseEntity<ApiResponse> publishOrSchedule(
            @PathVariable Long courseId,
            @RequestBody(required = false) CoursePublishRequest req,
            Authentication auth
    ) {
        return ResponseEntity.ok(new ApiResponse("Course publication status updated",
                courseService.publishOrScheduleCourse(courseId, req, principal(auth))));
    }

    @PostMapping("/{courseId}/archive")
    public ResponseEntity<ApiResponse> archiveCourse(@PathVariable Long courseId, Authentication auth) {
        return ResponseEntity.ok(new ApiResponse("Course archived",
                courseService.archiveCourse(courseId, principal(auth))));
    }

    @DeleteMapping("/{courseId}")
    public ResponseEntity<ApiResponse> deleteCourse(@PathVariable Long courseId, Authentication auth) {
        courseService.deleteCourse(courseId, principal(auth));
        return ResponseEntity.ok(new ApiResponse("Course deleted", null));
    }

    // ── Modules & Lessons ─────────────────────────────────────────────────────

    @PostMapping("/{courseId}/modules")
    public ResponseEntity<ApiResponse> addModule(
            @PathVariable Long courseId,
            @Valid @RequestBody ModuleSaveRequest req,
            Authentication auth
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(new ApiResponse("Module added", courseService.addModule(courseId, req, principal(auth))));
    }

    @PutMapping("/{courseId}/modules/{moduleId}")
    public ResponseEntity<ApiResponse> updateModule(
            @PathVariable Long courseId,
            @PathVariable Long moduleId,
            @Valid @RequestBody ModuleSaveRequest req,
            Authentication auth
    ) {
        return ResponseEntity.ok(new ApiResponse("Module updated",
                courseService.updateModule(courseId, moduleId, req, principal(auth))));
    }

    @DeleteMapping("/{courseId}/modules/{moduleId}")
    public ResponseEntity<ApiResponse> deleteModule(
            @PathVariable Long courseId,
            @PathVariable Long moduleId,
            Authentication auth
    ) {
        courseService.deleteModule(courseId, moduleId, principal(auth));
        return ResponseEntity.ok(new ApiResponse("Module deleted", null));
    }

    @PutMapping("/{courseId}/modules/reorder")
    public ResponseEntity<ApiResponse> reorderModules(
            @PathVariable Long courseId,
            @Valid @RequestBody ReorderIdsRequest req,
            Authentication auth
    ) {
        return ResponseEntity.ok(new ApiResponse("Modules reordered",
                courseService.reorderModules(courseId, req, principal(auth))));
    }

    @PostMapping("/{courseId}/modules/{moduleId}/lessons")
    public ResponseEntity<ApiResponse> addLesson(
            @PathVariable Long courseId,
            @PathVariable Long moduleId,
            @Valid @RequestBody LessonSaveRequest req,
            Authentication auth
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(new ApiResponse("Lesson added", courseService.addLesson(courseId, moduleId, req, principal(auth))));
    }

    @PutMapping("/{courseId}/lessons/{lessonId}")
    public ResponseEntity<ApiResponse> updateLesson(
            @PathVariable Long courseId,
            @PathVariable Long lessonId,
            @Valid @RequestBody LessonSaveRequest req,
            Authentication auth
    ) {
        return ResponseEntity.ok(new ApiResponse("Lesson updated",
                courseService.updateLesson(courseId, lessonId, req, principal(auth))));
    }

    @DeleteMapping("/{courseId}/lessons/{lessonId}")
    public ResponseEntity<ApiResponse> deleteLesson(
            @PathVariable Long courseId,
            @PathVariable Long lessonId,
            Authentication auth
    ) {
        courseService.deleteLesson(courseId, lessonId, principal(auth));
        return ResponseEntity.ok(new ApiResponse("Lesson deleted", null));
    }

    @PutMapping("/{courseId}/modules/{moduleId}/lessons/reorder")
    public ResponseEntity<ApiResponse> reorderLessons(
            @PathVariable Long courseId,
            @PathVariable Long moduleId,
            @Valid @RequestBody ReorderIdsRequest req,
            Authentication auth
    ) {
        return ResponseEntity.ok(new ApiResponse("Lessons reordered",
                courseService.reorderLessons(courseId, moduleId, req, principal(auth))));
    }

    // ── Assessments ───────────────────────────────────────────────────────────

    @PostMapping("/{courseId}/assessments/attach")
    public ResponseEntity<ApiResponse> attachAssessment(
            @PathVariable Long courseId,
            @Valid @RequestBody AttachAssessmentRequest req,
            Authentication auth
    ) {
        return ResponseEntity.ok(new ApiResponse("Assessment attached to course",
                courseService.attachAssessment(courseId, req, principal(auth))));
    }

    @PostMapping("/{courseId}/assessments/create")
    public ResponseEntity<ApiResponse> createAndAttachAssessment(
            @PathVariable Long courseId,
            @Valid @RequestBody CreateInlineAssessmentRequest req,
            Authentication auth
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(new ApiResponse("Assessment created & attached",
                courseService.createAndAttachAssessment(courseId, req, principal(auth))));
    }

    @DeleteMapping("/{courseId}/assessments/{quizId}")
    public ResponseEntity<ApiResponse> detachAssessment(
            @PathVariable Long courseId,
            @PathVariable Long quizId,
            Authentication auth
    ) {
        courseService.detachAssessment(courseId, quizId, principal(auth));
        return ResponseEntity.ok(new ApiResponse("Assessment detached", null));
    }

    // ── Enrollments ───────────────────────────────────────────────────────────

    @GetMapping("/{courseId}/enrollments")
    public ResponseEntity<ApiResponse> listEnrollments(@PathVariable Long courseId, Authentication auth) {
        return ResponseEntity.ok(new ApiResponse("Enrollments retrieved",
                enrollmentService.listCourseEnrollments(courseId, principal(auth))));
    }

    @PostMapping("/{courseId}/enrollments/students")
    public ResponseEntity<ApiResponse> enrollSelected(
            @PathVariable Long courseId,
            @Valid @RequestBody EnrollSelectedStudentsRequest req,
            Authentication auth
    ) {
        return ResponseEntity.ok(new ApiResponse("Students enrolled",
                enrollmentService.enrollSelectedStudents(courseId, req, principal(auth))));
    }

    @PostMapping("/{courseId}/enrollments/invite")
    public ResponseEntity<ApiResponse> inviteByEmail(
            @PathVariable Long courseId,
            @Valid @RequestBody InviteStudentsRequest req,
            Authentication auth
    ) {
        return ResponseEntity.ok(new ApiResponse("Students invited",
                enrollmentService.inviteStudentsByEmail(courseId, req, principal(auth))));
    }

    @PostMapping("/{courseId}/enrollments/{enrollmentId}/decision")
    public ResponseEntity<ApiResponse> decideEnrollment(
            @PathVariable Long courseId,
            @PathVariable Long enrollmentId,
            @Valid @RequestBody EnrollmentDecisionRequest req,
            Authentication auth
    ) {
        return ResponseEntity.ok(new ApiResponse("Enrollment request updated",
                enrollmentService.decideEnrollmentRequest(courseId, enrollmentId, req, principal(auth))));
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
