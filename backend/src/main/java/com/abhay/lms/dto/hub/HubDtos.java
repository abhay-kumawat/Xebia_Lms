package com.abhay.lms.dto.hub;

import com.abhay.lms.dto.intelligence.IntelligenceDtos.LearningRecommendationDto;
import com.abhay.lms.dto.intelligence.IntelligenceDtos.StudentLearningIntelligenceResponse;
import com.abhay.lms.entity.hub.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public final class HubDtos {

    private HubDtos() {}

    // ── Module 1 & 5: Overview, Streak & Timeline ─────────────────────────────

    public record StreakStatsDto(
            int currentStreakDays,
            int longestStreakDays,
            LocalDate lastActiveDate,
            int weeklyGoalMinutes,
            long minutesThisWeek,
            long minutesThisMonth
    ) {}

    public record TimelineComparisonBucket(
            String periodLabel,
            long learningMinutes,
            int lessonsCompleted,
            int quizzesTaken,
            int assignmentsSubmitted,
            int challengesSubmitted,
            int eventsCount
    ) {}

    public record LearningEventDto(
            Long id,
            LearningEventType eventType,
            String title,
            String description,
            Long courseId,
            String referenceId,
            Double scoreOrProgress,
            Integer minutesSpent,
            LocalDateTime occurredAt
    ) {}

    public record StudentHubOverviewResponse(
            Long studentId,
            String studentName,
            String studentEmail,
            double overallLearningProgressPercent,
            double courseCompletionPercent,
            double quizPerformancePercent,
            double assignmentPerformancePercent,
            double averageSkillProficiencyPercent,
            int challengeProjectsCount,
            int verifiedCertificatesCount,
            StreakStatsDto streak,
            List<LearningRecommendationDto> recommendations,
            List<LearningEventDto> recentActivities,
            List<TimelineComparisonBucket> weeklyComparison,
            List<TimelineComparisonBucket> monthlyComparison,
            StudentLearningIntelligenceResponse coreIntelligence
    ) {}

    // ── Module 3: Knowledge Graph ─────────────────────────────────────────────

    public record KnowledgeNodeDto(
            Long id,
            Long courseId,
            String courseTitle,
            Long moduleId,
            Long lessonId,
            Long quizId,
            String title,
            String slug,
            String categoryName,
            String skillTag,
            String summary,
            TopicMasteryState masteryState,
            double masteryScore,
            String evidenceNotes,
            String lessonRoute,
            String quizRoute,
            List<Long> prerequisiteIds
    ) {}

    public record KnowledgeEdgeDto(
            Long id,
            Long prerequisiteTopicId,
            String prerequisiteTitle,
            Long targetTopicId,
            String targetTitle,
            String relationType
    ) {}

    public record PrerequisiteRecommendationDto(
            Long weakTopicId,
            String weakTopicTitle,
            Long prerequisiteTopicId,
            String prerequisiteTitle,
            TopicMasteryState prerequisiteState,
            String reason,
            String actionRoute
    ) {}

    public record KnowledgeGraphResponse(
            List<KnowledgeNodeDto> nodes,
            List<KnowledgeEdgeDto> edges,
            int masteredCount,
            int inProgressCount,
            int needsImprovementCount,
            int notStartedCount,
            List<PrerequisiteRecommendationDto> prerequisiteRecommendations
    ) {}

    public record CreateKnowledgeTopicRequest(
            Long courseId,
            Long moduleId,
            Long lessonId,
            Long quizId,
            String title,
            String categoryName,
            String skillTag,
            String summary,
            Long prerequisiteTopicId
    ) {}

    public record CreateKnowledgeEdgeRequest(
            Long prerequisiteTopicId,
            Long targetTopicId,
            String relationType
    ) {}

    // ── Module 4: Skill Intelligence ──────────────────────────────────────────

    public record SkillRadarPoint(
            String skillName,
            String category,
            double scorePercent,
            String proficiencyLevel,
            int evidenceCount,
            Double courseEvidenceScore,
            Double quizEvidenceScore,
            Double assignmentEvidenceScore,
            Double projectEvidenceScore,
            Double evaluationEvidenceScore,
            String evidenceSummary
    ) {}

    public record SkillSnapshotDto(
            String skillName,
            double scorePercent,
            String sourceType,
            String sourceTitle,
            LocalDateTime recordedAt
    ) {}

    public record SkillIntelligenceResponse(
            double overallSkillIndex,
            List<SkillRadarPoint> radarSkills,
            List<SkillRadarPoint> strengths,
            List<SkillRadarPoint> weaknesses,
            List<SkillSnapshotDto> skillTimeline,
            int verifiedCredentialsCount
    ) {}

    // ── Module 2: AI Learning Assistant ───────────────────────────────────────

    public record PracticeQuestionItem(
            String question,
            List<String> options,
            String correctOption,
            String explanation,
            String hint
    ) {}

    public record ResourceCitation(
            String sourceType,
            String title,
            String courseTitle,
            String route
    ) {}

    public record AiMessageDto(
            Long id,
            String sender,
            String content,
            List<ResourceCitation> citations,
            List<PracticeQuestionItem> practiceQuestions,
            LocalDateTime createdAt
    ) {}

    public record AiConversationDto(
            Long id,
            Long courseId,
            String courseTitle,
            String topicTitle,
            AiAssistantMode mode,
            String title,
            LocalDateTime updatedAt,
            List<AiMessageDto> messages
    ) {}

    public record AiChatRequest(
            Long conversationId,
            Long courseId,
            String topicTitle,
            AiAssistantMode mode,
            String message
    ) {}

    public record AiAssistantStateResponse(
            boolean assistantEnabled,
            boolean socraticModeEnabled,
            boolean strictLmsGrounding,
            int remainingDailyQueries,
            List<AiConversationDto> conversations
    ) {}

    // ── Module 6: Challenge Arena ─────────────────────────────────────────────

    public record ChallengeSubmissionDto(
            Long id,
            Long challengeId,
            String challengeTitle,
            Long studentId,
            String studentName,
            String studentEmail,
            String githubRepoUrl,
            String liveDemoUrl,
            String documentationUrl,
            String documentationFileName,
            String summaryNotes,
            ChallengeSubmissionStatus status,
            Integer score,
            Integer maxScore,
            String teacherFeedback,
            LocalDateTime submittedAt,
            LocalDateTime evaluatedAt
    ) {}

    public record ChallengeSummaryDto(
            Long id,
            String title,
            String slug,
            String category,
            ChallengeDifficulty difficulty,
            String description,
            String instructions,
            Long courseId,
            String courseTitle,
            List<String> skillTags,
            Integer maxScore,
            LocalDateTime deadline,
            ChallengeStatus status,
            String createdByName,
            long registrationsCount,
            long submissionsCount,
            boolean registeredByMe,
            ChallengeSubmissionDto mySubmission
    ) {}

    public record ChallengeLeaderboardEntry(
            int rank,
            Long studentId,
            String studentName,
            long challengesCompleted,
            int totalScore,
            double averageScorePercent,
            List<String> topSkills
    ) {}

    public record CreateChallengeRequest(
            String title,
            String category,
            ChallengeDifficulty difficulty,
            String description,
            String instructions,
            Long courseId,
            String skillTags,
            Integer maxScore,
            LocalDateTime deadline,
            ChallengeStatus status
    ) {}

    public record SubmitChallengeRequest(
            String githubRepoUrl,
            String liveDemoUrl,
            String documentationUrl,
            String documentationFileName,
            String documentationStorageKey,
            String summaryNotes
    ) {}

    public record EvaluateChallengeSubmissionRequest(
            Integer score,
            ChallengeSubmissionStatus status,
            String teacherFeedback
    ) {}

    // ── Module 7: Career Readiness ────────────────────────────────────────────

    public record RoleSkillRequirementDto(
            String skillName,
            double targetPercent,
            double studentPercent,
            String status, // MET, PARTIAL, GAP
            String evidenceSource
    ) {}

    public record CareerRoleOptionDto(
            String roleKey,
            String title,
            String track,
            String description,
            List<String> requiredSkillNames
    ) {}

    public record RecommendedCatalogCourseDto(
            Long courseId,
            String title,
            String level,
            String categoryName,
            List<String> matchedSkills,
            String route
    ) {}

    public record InterviewPrepStepDto(
            String phase,
            String topic,
            String priority,
            String recommendedPractice,
            String why
    ) {}

    public record CareerReadinessResponse(
            String targetRoleKey,
            String targetRoleTitle,
            double readinessScore,
            String readinessFormulaBreakdown,
            String disclaimer,
            String resumeFileName,
            String resumeUrl,
            LocalDateTime resumeUploadedAt,
            List<String> extractedResumeSkills,
            List<RoleSkillRequirementDto> skillComparison,
            List<RoleSkillRequirementDto> skillGaps,
            List<RecommendedCatalogCourseDto> recommendedCourses,
            List<ChallengeSummaryDto> recommendedChallenges,
            List<InterviewPrepStepDto> interviewRoadmap,
            List<CareerRoleOptionDto> availableRoles
    ) {}

    public record SelectTargetRoleRequest(String roleKey) {}

    // ── Module 8 & 9: Teacher Content AI + Admin Governance ───────────────────

    public record TeacherGeneratedDraftDto(
            Long courseId,
            String courseTitle,
            String sourceFileName,
            int extractedWordCount,
            List<String> suggestedLessonOutlines,
            List<String> suggestedTopics,
            List<PracticeQuestionItem> suggestedPracticeQuestions,
            int savedTopicsCount
    ) {}

    public record AiFeatureConfigDto(
            boolean assistantEnabled,
            boolean socraticModeEnabled,
            boolean knowledgeGraphEnabled,
            boolean challengeArenaEnabled,
            boolean careerReadinessEnabled,
            boolean teacherContentAiEnabled,
            boolean strictLmsGrounding,
            int maxDailyAssistantQueries,
            LocalDateTime updatedAt
    ) {}

    public record CoursePerformanceStatDto(
            Long courseId,
            String title,
            String categoryName,
            String status,
            long enrollmentsCount,
            double avgProgressPercent,
            double avgQuizPercent
    ) {}

    public record TeacherActivityStatDto(
            Long teacherId,
            String teacherName,
            String teacherEmail,
            int coursesCreated,
            int quizzesCreated,
            int challengesCreated,
            int challengeReviewsCompleted
    ) {}

    public record AuditLogSummaryDto(
            Long id,
            String actorEmail,
            String actorRole,
            String action,
            String entityType,
            String entityId,
            String details,
            LocalDateTime createdAt
    ) {}

    public record AdminHubGovernanceResponse(
            AiFeatureConfigDto aiConfig,
            long totalLearningEvents,
            long totalAiConversations,
            long totalAiMessages,
            long totalChallenges,
            long totalChallengeSubmissions,
            double averageCareerReadinessPercent,
            List<ChallengeSummaryDto> challenges,
            List<LearningEventDto> recentLearningEvents,
            List<CoursePerformanceStatDto> coursePerformance,
            List<TeacherActivityStatDto> teacherActivity,
            List<AuditLogSummaryDto> recentAuditLogs
    ) {}
}
