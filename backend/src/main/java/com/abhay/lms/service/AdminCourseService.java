package com.abhay.lms.service;

import com.abhay.lms.cache.RedisService;
import com.abhay.lms.dto.course.CoursePlatformDtos.*;
import com.abhay.lms.entity.learning.*;
import com.abhay.lms.repository.*;
import com.abhay.lms.security.AuthenticatedUserPrincipal;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
public class AdminCourseService {

    private final CourseRepository courseRepository;
    private final CourseEnrollmentRepository enrollmentRepository;
    private final AssessmentPolicyRepository policyRepository;
    private final AssessmentPolicyService policyService;
    private final CourseAnalyticsService analyticsService;
    private final CourseEnrollmentService enrollmentService;
    private final CourseAccessSupport accessSupport;
    private final NotificationService notificationService;
    private final AuditLogService auditLogService;
    private final RedisService redisService;

    public AdminCourseService(
            CourseRepository courseRepository,
            CourseEnrollmentRepository enrollmentRepository,
            AssessmentPolicyRepository policyRepository,
            AssessmentPolicyService policyService,
            CourseAnalyticsService analyticsService,
            CourseEnrollmentService enrollmentService,
            CourseAccessSupport accessSupport,
            NotificationService notificationService,
            AuditLogService auditLogService,
            RedisService redisService
    ) {
        this.courseRepository = courseRepository;
        this.enrollmentRepository = enrollmentRepository;
        this.policyRepository = policyRepository;
        this.policyService = policyService;
        this.analyticsService = analyticsService;
        this.enrollmentService = enrollmentService;
        this.accessSupport = accessSupport;
        this.notificationService = notificationService;
        this.auditLogService = auditLogService;
        this.redisService = redisService;
    }

    public AdminCourseDashboardDto getAdminOverview(AuthenticatedUserPrincipal admin) {
        TeacherCourseAnalyticsSummary summary = analyticsService.getCourseAnalytics(admin, true);
        AssessmentPolicyEntity policy = policyService.getPolicy();

        List<CourseEntity> allCourses = courseRepository.findAllWithCategory();
        List<CourseSummaryDto> courseDtos = allCourses.stream()
                .map(c -> accessSupport.toSummaryDto(c, null))
                .toList();

        List<CourseEnrollmentDto> recentEnrollments = new ArrayList<>();
        for (CourseEntity c : allCourses) {
            recentEnrollments.addAll(enrollmentService.toEnrollmentDtos(
                    c, enrollmentRepository.findByCourseIdOrderByEnrolledAtDesc(c.getId())));
        }
        recentEnrollments.sort((a, b) -> {
            if (a.enrolledAt() == null && b.enrolledAt() == null) return 0;
            if (a.enrolledAt() == null) return 1;
            if (b.enrolledAt() == null) return -1;
            return b.enrolledAt().compareTo(a.enrolledAt());
        });
        if (recentEnrollments.size() > 50) {
            recentEnrollments = recentEnrollments.subList(0, 50);
        }

        return new AdminCourseDashboardDto(
                summary,
                Boolean.TRUE.equals(policy.getRequireAdminApprovalForCourse()),
                courseDtos,
                recentEnrollments
        );
    }

    @Transactional
    public CourseSummaryDto approveCourse(Long courseId, AuthenticatedUserPrincipal admin) {
        CourseEntity course = accessSupport.requireCourse(courseId);
        course.setCourseStatus(CourseStatus.PUBLISHED);
        course.setIsPublished(true);
        course.setIsActive(true);
        course.setApprovedById(admin.id());
        course.setApprovedAt(LocalDateTime.now());
        course.setPublishedAt(LocalDateTime.now());
        course.setRejectionReason(null);
        course = courseRepository.save(course);

        accessSupport.recordVersionSnapshot(course, admin, "Approved and published by Admin");
        if (course.getCreatorId() != null) {
            notificationService.notify(
                    course.getCreatorId(),
                    "Course Approved: " + course.getTitle(),
                    "Your course '" + course.getTitle() + "' was approved and published.",
                    NotificationType.COURSE_APPROVED,
                    "COURSE",
                    courseId,
                    "/teacher/courses"
            );
        }
        auditLogService.log(admin, "ADMIN_APPROVE_COURSE", "Course", String.valueOf(courseId), course.getTitle());
        redisService.delete("courses_all");
        redisService.delete("course_" + courseId);
        return accessSupport.toSummaryDto(course, null);
    }

    @Transactional
    public CourseSummaryDto rejectCourse(Long courseId, String reason, AuthenticatedUserPrincipal admin) {
        CourseEntity course = accessSupport.requireCourse(courseId);
        course.setCourseStatus(CourseStatus.REJECTED);
        course.setIsPublished(false);
        course.setRejectionReason(reason);
        course = courseRepository.save(course);

        accessSupport.recordVersionSnapshot(course, admin, "Rejected by Admin: " + reason);
        if (course.getCreatorId() != null) {
            notificationService.notify(
                    course.getCreatorId(),
                    "Course Needs Revisions: " + course.getTitle(),
                    "Admin rejected '" + course.getTitle() + "': " + reason,
                    NotificationType.COURSE_REJECTED,
                    "COURSE",
                    courseId,
                    "/teacher/courses/" + courseId + "/builder"
            );
        }
        auditLogService.log(admin, "ADMIN_REJECT_COURSE", "Course", String.valueOf(courseId), reason);
        redisService.delete("courses_all");
        redisService.delete("course_" + courseId);
        return accessSupport.toSummaryDto(course, null);
    }

    @Transactional
    public CourseSummaryDto toggleActive(Long courseId, boolean active, AuthenticatedUserPrincipal admin) {
        CourseEntity course = accessSupport.requireCourse(courseId);
        course.setIsActive(active);
        course = courseRepository.save(course);
        auditLogService.log(admin, active ? "ACTIVATE_COURSE" : "DEACTIVATE_COURSE",
                "Course", String.valueOf(courseId), course.getTitle());
        redisService.delete("courses_all");
        redisService.delete("course_" + courseId);
        return accessSupport.toSummaryDto(course, null);
    }

    @Transactional
    public CourseSummaryDto archiveCourse(Long courseId, AuthenticatedUserPrincipal admin) {
        CourseEntity course = accessSupport.requireCourse(courseId);
        course.setCourseStatus(CourseStatus.ARCHIVED);
        course.setIsPublished(false);
        course.setArchivedAt(LocalDateTime.now());
        course = courseRepository.save(course);
        accessSupport.recordVersionSnapshot(course, admin, "Archived by Admin");
        auditLogService.log(admin, "ADMIN_ARCHIVE_COURSE", "Course", String.valueOf(courseId), course.getTitle());
        redisService.delete("courses_all");
        redisService.delete("course_" + courseId);
        return accessSupport.toSummaryDto(course, null);
    }

    @Transactional
    public boolean updateCourseApprovalPolicy(boolean requireApproval, AuthenticatedUserPrincipal admin) {
        AssessmentPolicyEntity policy = policyService.getPolicy();
        policy.setRequireAdminApprovalForCourse(requireApproval);
        policy.setUpdatedById(admin.id());
        policyRepository.save(policy);
        auditLogService.log(admin, "UPDATE_COURSE_POLICY", "AssessmentPolicy", "1",
                "requireAdminApprovalForCourse=" + requireApproval);
        return requireApproval;
    }
}
