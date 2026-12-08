package com.abhay.lms.dto.course;

import com.abhay.lms.entity.learning.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;
import java.util.List;

public final class CoursePlatformDtos {

    private CoursePlatformDtos() {}

    // ── Course Builder Requests ───────────────────────────────────────────────

    public record CourseUpsertRequest(
            @NotBlank(message = "Course title is required") String title,
            String slug,
            String shortDescription,
            String description,
            @NotNull(message = "Category is required") Long categoryId,
            String thumbnail,
            String bannerImage,
            String youtubeVideoUrl,
            String primaryKeyword,
            String level,
            String language,
            String duration,
            String instructorName,
            String learningOutcomes,
            String prerequisites,
            String targetAudience,
            CourseVisibility visibility,
            EnrollmentMode enrollmentMode,
            LocalDateTime startDate,
            LocalDateTime endDate,
            Integer enrollmentLimit,
            Boolean certificateEnabled,
            Long certificateTemplateId,
            CompletionCriteria completionCriteria,
            Integer minCompletionPercent,
            String changeSummary
    ) {}

    public record ModuleSaveRequest(
            @NotBlank(message = "Module title is required") String title,
            String description,
            Integer moduleOrder,
            Boolean isActive
    ) {}

    public record ReorderIdsRequest(
            @NotNull List<Long> orderedIds
    ) {}

    public record LessonResourceRequest(
            Long id,
            @NotBlank String title,
            LessonType resourceType,
            @NotBlank String fileUrl,
            String fileName,
            Long fileSize,
            String mimeType,
            Integer orderIndex
    ) {}

    public record LessonSaveRequest(
            @NotBlank(message = "Lesson title is required") String title,
            String description,
            @NotNull LessonType lessonType,
            Integer lessonOrder,
            Integer durationMinutes,
            String contentUrl,
            String storageKey,
            String fileName,
            Long fileSize,
            String mimeType,
            String textContent,
            String externalUrl,
            Boolean isPreview,
            Boolean isMandatory,
            List<LessonResourceRequest> resources
    ) {}

    public record AttachAssessmentRequest(
            @NotNull Long quizId,
            Long moduleId,
            CourseAssessmentRole assessmentRole,
            String titleOverride,
            Boolean requiredForCompletion,
            Integer passingPercent,
            Integer maxMarks,
            LocalDateTime dueDate,
            Integer orderIndex
    ) {}

    public record CreateInlineAssessmentRequest(
            @NotBlank String title,
            String description,
            String instructions,
            Long moduleId,
            CourseAssessmentRole assessmentRole,
            Integer durationMinutes,
            Integer totalMarks,
            Integer passingPercent,
            Integer maxAttempts,
            LocalDateTime dueDate,
            Boolean requiredForCompletion,
            Boolean certificateEnabled
    ) {}

    public record CourseSettingsRequest(
            CourseVisibility visibility,
            EnrollmentMode enrollmentMode,
            LocalDateTime startDate,
            LocalDateTime endDate,
            Integer enrollmentLimit,
            Boolean certificateEnabled,
            Long certificateTemplateId,
            CompletionCriteria completionCriteria,
            Integer minCompletionPercent,
            String changeSummary
    ) {}

    public record CoursePublishRequest(
            Boolean saveAsDraft,
            LocalDateTime scheduledPublishAt,
            String changeSummary
    ) {}

    // ── Enrollment & Progress Requests ────────────────────────────────────────

    public record EnrollSelectedStudentsRequest(
            @NotNull List<Long> studentIds
    ) {}

    public record InviteStudentsRequest(
            @NotNull List<String> emails,
            String message
    ) {}

    public record StudentSelfEnrollRequest(
            String message
    ) {}

    public record EnrollmentDecisionRequest(
            @NotNull Boolean approve,
            String reason
    ) {}

    public record LessonProgressUpdateRequest(
            Boolean completed,
            Integer lastPositionSeconds,
            Long timeSpentDeltaSeconds
    ) {}

    // ── Admin Governance Requests ─────────────────────────────────────────────

    public record AdminCourseRejectRequest(
            @NotBlank(message = "Rejection reason is required") String reason
    ) {}

    public record AdminCoursePolicyRequest(
            Boolean requireAdminApprovalForCourse
    ) {}

    // ── Responses ─────────────────────────────────────────────────────────────

    public record LessonResourceDto(
            Long id,
            String title,
            LessonType resourceType,
            String fileUrl,
            String fileName,
            Long fileSize,
            String mimeType,
            Integer orderIndex
    ) {}

    public record LessonDto(
            Long id,
            Long courseId,
            Long moduleId,
            String title,
            String description,
            LessonType lessonType,
            Integer lessonOrder,
            Integer durationMinutes,
            String contentUrl,
            String storageKey,
            String fileName,
            Long fileSize,
            String mimeType,
            String textContent,
            String externalUrl,
            Boolean isPreview,
            Boolean isMandatory,
            Boolean completed,
            Integer lastPositionSeconds,
            List<LessonResourceDto> resources
    ) {}

    public record ModuleDetailDto(
            Long id,
            String title,
            String description,
            Integer moduleOrder,
            Boolean isActive,
            Boolean completed,
            Integer completedLessons,
            Integer totalLessons,
            List<LessonDto> lessons
    ) {}

    public record CourseAssessmentDto(
            Long id,
            Long courseId,
            Long moduleId,
            Long quizId,
            String title,
            String description,
            CourseAssessmentRole assessmentRole,
            QuizStatus quizStatus,
            Integer durationMinutes,
            Integer totalMarks,
            Integer passingPercent,
            Integer maxAttempts,
            Boolean requiredForCompletion,
            LocalDateTime dueDate,
            Integer orderIndex,
            Boolean studentPassed,
            Double studentBestPercent,
            String studentAttemptStatus
    ) {}

    public record CourseVersionDto(
            Long id,
            Integer versionNumber,
            CourseStatus statusSnapshot,
            String editedByName,
            String changeSummary,
            LocalDateTime createdAt
    ) {}

    public record CourseSummaryDto(
            Long id,
            String title,
            String slug,
            String shortDescription,
            String description,
            Long categoryId,
            String categoryName,
            String thumbnail,
            String bannerImage,
            String youtubeVideoUrl,
            String primaryKeyword,
            Boolean hasYoutubeVideo,
            String level,
            String language,
            String duration,
            Long creatorId,
            String creatorEmail,
            String instructorName,
            CourseStatus courseStatus,
            CourseVisibility visibility,
            EnrollmentMode enrollmentMode,
            LocalDateTime startDate,
            LocalDateTime endDate,
            Integer enrollmentLimit,
            Boolean certificateEnabled,
            CompletionCriteria completionCriteria,
            Integer minCompletionPercent,
            Boolean isActive,
            Boolean isPublished,
            Integer versionNumber,
            Integer moduleCount,
            Integer lessonCount,
            Integer assessmentCount,
            Long enrolledCount,
            Long pendingRequestCount,
            Double averageProgressPercent,
            Double completionRatePercent,
            EnrollmentStatus myEnrollmentStatus,
            Double myProgressPercent,
            Boolean myCourseCompleted,
            String myCertificateId,
            LocalDateTime scheduledPublishAt,
            LocalDateTime publishedAt,
            LocalDateTime archivedAt,
            String rejectionReason,
            LocalDateTime createdAt,
            LocalDateTime updatedAt
    ) {}

    public record CourseDetailDto(
            CourseSummaryDto summary,
            String learningOutcomes,
            String prerequisites,
            String targetAudience,
            Long certificateTemplateId,
            List<ModuleDetailDto> modules,
            List<CourseAssessmentDto> assessments,
            List<CourseVersionDto> versionHistory
    ) {}

    public record CourseEnrollmentDto(
            Long id,
            Long courseId,
            String courseTitle,
            Long studentId,
            String studentName,
            String studentEmail,
            EnrollmentStatus enrollmentStatus,
            String enrollmentSource,
            String requestMessage,
            String rejectionReason,
            Double progressPercent,
            Integer completedLessonsCount,
            Integer totalLessonsCount,
            Boolean completed,
            String certificateId,
            LocalDateTime enrolledAt,
            LocalDateTime approvedAt,
            LocalDateTime completedAt
    ) {}

    public record CourseLearningPlayerDto(
            CourseSummaryDto course,
            String learningOutcomes,
            String prerequisites,
            String targetAudience,
            List<ModuleDetailDto> modules,
            List<CourseAssessmentDto> assessments,
            Double progressPercent,
            Integer completedLessonsCount,
            Integer totalLessonsCount,
            Integer completedModulesCount,
            Integer totalModulesCount,
            Integer passedQuizzesCount,
            Integer totalRequiredQuizzesCount,
            Long lastAccessedModuleId,
            Long lastAccessedLessonId,
            LocalDateTime lastAccessedAt,
            Boolean courseCompleted,
            LocalDateTime courseCompletedAt,
            String certificateId
    ) {}

    public record CourseAnalyticsItem(
            Long courseId,
            String title,
            String categoryName,
            CourseStatus status,
            Long enrolledStudents,
            Long completedStudents,
            Double completionRatePercent,
            Double averageProgressPercent,
            Double averageQuizScorePercent,
            Long certificatesIssued
    ) {}

    public record TeacherCourseAnalyticsSummary(
            long totalCourses,
            long publishedCourses,
            long draftCourses,
            long archivedCourses,
            long pendingApprovalCourses,
            long totalEnrolledStudents,
            double overallCompletionRatePercent,
            double averageStudentProgressPercent,
            double averageAssessmentPerformancePercent,
            List<CourseAnalyticsItem> courses
    ) {}

    public record AdminCourseDashboardDto(
            TeacherCourseAnalyticsSummary summary,
            boolean requireAdminApprovalForCourse,
            List<CourseSummaryDto> allCourses,
            List<CourseEnrollmentDto> recentEnrollments
    ) {}
}
