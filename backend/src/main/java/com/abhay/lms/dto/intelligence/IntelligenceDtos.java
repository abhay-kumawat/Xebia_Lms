package com.abhay.lms.dto.intelligence;

import com.abhay.lms.entity.learning.CertificateStatus;

import java.time.LocalDateTime;
import java.util.List;

public final class IntelligenceDtos {

    private IntelligenceDtos() {}

    // ── Shared Value Objects ──────────────────────────────────────────────────

    public record ExplainableMetricRule(
            String metricName,
            String formulaDescription
    ) {}

    public record TopicPerformanceDto(
            String topicName,
            Long courseId,
            String courseTitle,
            double scorePercent,
            double quizAvgPercent,
            double courseProgressPercent,
            int quizAttemptsCount,
            int quizzesPassedCount,
            int lessonsCompleted,
            int totalLessons,
            String strengthLabel, // STRONG, DEVELOPING, WEAK
            String explanation
    ) {}

    public record LearningTimelinePoint(
            String dateLabel,
            String eventType, // QUIZ, LESSON, COURSE_COMPLETION
            String title,
            double scoreOrProgressPercent
    ) {}

    public record LearningRecommendationDto(
            String id,
            String recommendationType, // NEXT_LESSON, REVISION_MATERIAL, PRACTICE_QUIZ, COURSE_COMPLETION
            String priority,           // HIGH, MEDIUM, LOW
            String title,
            String courseTitle,
            String reason,
            String actionLabel,
            String actionRoute
    ) {}

    public record AcademicSupportIndicator(
            String supportLevel, // LOW, MEDIUM, HIGH
            boolean requiresSupport,
            List<String> reasons,
            double compositeScorePercent,
            double averageQuizPercent,
            double averageCourseProgressPercent,
            long totalLearningMinutes,
            LocalDateTime lastActivityAt
    ) {}

    // ── Feature 1 & 4: Student Intelligence & Personalized Learning Path ──────

    public record StudentLearningIntelligenceResponse(
            Long studentId,
            String studentName,
            String studentEmail,
            double overallReadinessScore,
            double averageQuizScorePercent,
            double averageCourseProgressPercent,
            long totalLearningMinutes,
            int enrolledCoursesCount,
            int completedCoursesCount,
            int totalQuizzesTaken,
            int passedQuizzesCount,
            int verifiedCertificatesCount,
            AcademicSupportIndicator supportIndicator,
            List<TopicPerformanceDto> strongTopics,
            List<TopicPerformanceDto> weakTopics,
            List<TopicPerformanceDto> allTopics,
            List<LearningRecommendationDto> personalizedPath,
            List<LearningTimelinePoint> progressTimeline,
            List<ExplainableMetricRule> explainableRules
    ) {}

    // ── Feature 2: Smart Skill Passport ───────────────────────────────────────

    public record SkillEntryDto(
            String skillName,
            String categoryName,
            String proficiencyLevel, // VERIFIED_MASTER, PROFICIENT, INTERMEDIATE, FOUNDATIONAL
            double scorePercent,
            int coursesCount,
            int quizzesPassedCount,
            boolean certificateVerified,
            String evidenceSummary
    ) {}

    public record VerifiedCredentialDto(
            String certificateId,
            String certificateType, // COURSE or QUIZ
            String title,
            String courseName,
            String issuerTeacherName,
            String scoreDisplay,
            CertificateStatus status,
            LocalDateTime issuedAt,
            String verifyPath
    ) {}

    public record StudentSkillPassportResponse(
            Long studentId,
            String studentName,
            String studentEmail,
            String passportHeadline,
            double overallSkillIndex,
            int totalSkillsCount,
            int masterSkillsCount,
            int completedCoursesCount,
            int quizzesPassedCount,
            int verifiedCertificatesCount,
            long totalLearningMinutes,
            LocalDateTime generatedAt,
            List<SkillEntryDto> skills,
            List<VerifiedCredentialDto> verifiedCredentials
    ) {}

    // ── Feature 3 & Admin: Teacher / Platform Intelligence Dashboard ──────────

    public record StudentSupportSummaryDto(
            Long studentId,
            String studentName,
            String studentEmail,
            int enrolledCoursesCount,
            double averageProgressPercent,
            double averageQuizScorePercent,
            long totalLearningMinutes,
            int quizzesPassedCount,
            int quizzesFailedCount,
            String supportLevel, // HIGH, MEDIUM, LOW
            List<String> supportReasons,
            LocalDateTime lastActivityAt
    ) {}

    public record DifficultTopicDto(
            Long quizId,
            String topicTitle,
            Long courseId,
            String courseTitle,
            int totalAttempts,
            int failedAttempts,
            double averageScorePercent,
            double passRatePercent,
            String difficultyRating, // CRITICAL, MODERATE, HEALTHY
            String recommendedAction
    ) {}

    public record TargetedActivityRecommendationDto(
            String title,
            String targetGroup,
            String rationale,
            String priority,
            String suggestedActionLabel,
            String suggestedRoute
    ) {}

    public record TeacherIntelligenceDashboardResponse(
            boolean platformWide,
            int totalStudentsAnalyzed,
            int studentsNeedingSupportCount,
            double classAverageQuizScorePercent,
            double classAverageCourseProgressPercent,
            int totalPublishedAssessmentsAnalyzed,
            int difficultTopicsCount,
            List<StudentSupportSummaryDto> students,
            List<DifficultTopicDto> difficultTopics,
            List<TargetedActivityRecommendationDto> targetedRecommendations,
            List<TopicPerformanceDto> categoryMasteryDistribution,
            List<ExplainableMetricRule> explainableRules
    ) {}
}
