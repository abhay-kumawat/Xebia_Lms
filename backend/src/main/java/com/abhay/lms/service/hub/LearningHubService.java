package com.abhay.lms.service.hub;

import com.abhay.lms.dto.hub.HubDtos.*;
import com.abhay.lms.dto.intelligence.IntelligenceDtos.*;
import com.abhay.lms.entity.auth.Role;
import com.abhay.lms.entity.auth.UserEntity;
import com.abhay.lms.entity.hub.*;
import com.abhay.lms.entity.learning.*;
import com.abhay.lms.exception.ResourceNotFoundException;
import com.abhay.lms.repository.*;
import com.abhay.lms.repository.hub.*;
import com.abhay.lms.security.AuthenticatedUserPrincipal;
import com.abhay.lms.service.AuditLogService;
import com.abhay.lms.service.LearningIntelligenceService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

@Service
public class LearningHubService {

    private final LearningIntelligenceService baseIntelligenceService;
    private final HubLearningTimelineService timelineService;
    private final KnowledgeGraphAndSkillService knowledgeAndSkillService;
    private final HubGovernanceService governanceService;
    private final ChallengeArenaService challengeArenaService;
    private final UserRepository userRepository;
    private final CourseRepository courseRepository;
    private final CourseEnrollmentRepository enrollmentRepository;
    private final CourseProgressRepository courseProgressRepository;
    private final QuizRepository quizRepository;
    private final QuizResultRepository resultRepository;
    private final CourseAssessmentLinkRepository assessmentLinkRepository;
    private final SubmissionRepository submissionRepository;
    private final LearningRecommendationRepository recommendationRepository;
    private final LearningEventRepository eventRepository;
    private final AiConversationRepository conversationRepository;
    private final AiMessageRepository messageRepository;
    private final ChallengeRepository challengeRepository;
    private final ChallengeSubmissionRepository challengeSubmissionRepository;
    private final CareerProfileRepository careerProfileRepository;
    private final AuditLogService auditLogService;

    public LearningHubService(
            LearningIntelligenceService baseIntelligenceService,
            HubLearningTimelineService timelineService,
            KnowledgeGraphAndSkillService knowledgeAndSkillService,
            HubGovernanceService governanceService,
            ChallengeArenaService challengeArenaService,
            UserRepository userRepository,
            CourseRepository courseRepository,
            CourseEnrollmentRepository enrollmentRepository,
            CourseProgressRepository courseProgressRepository,
            QuizRepository quizRepository,
            QuizResultRepository resultRepository,
            CourseAssessmentLinkRepository assessmentLinkRepository,
            SubmissionRepository submissionRepository,
            LearningRecommendationRepository recommendationRepository,
            LearningEventRepository eventRepository,
            AiConversationRepository conversationRepository,
            AiMessageRepository messageRepository,
            ChallengeRepository challengeRepository,
            ChallengeSubmissionRepository challengeSubmissionRepository,
            CareerProfileRepository careerProfileRepository,
            AuditLogService auditLogService
    ) {
        this.baseIntelligenceService = baseIntelligenceService;
        this.timelineService = timelineService;
        this.knowledgeAndSkillService = knowledgeAndSkillService;
        this.governanceService = governanceService;
        this.challengeArenaService = challengeArenaService;
        this.userRepository = userRepository;
        this.courseRepository = courseRepository;
        this.enrollmentRepository = enrollmentRepository;
        this.courseProgressRepository = courseProgressRepository;
        this.quizRepository = quizRepository;
        this.resultRepository = resultRepository;
        this.assessmentLinkRepository = assessmentLinkRepository;
        this.submissionRepository = submissionRepository;
        this.recommendationRepository = recommendationRepository;
        this.eventRepository = eventRepository;
        this.conversationRepository = conversationRepository;
        this.messageRepository = messageRepository;
        this.challengeRepository = challengeRepository;
        this.challengeSubmissionRepository = challengeSubmissionRepository;
        this.careerProfileRepository = careerProfileRepository;
        this.auditLogService = auditLogService;
    }

    @Transactional
    public StudentHubOverviewResponse getStudentHubOverview(Long studentId, AuthenticatedUserPrincipal actor) {
        StudentLearningIntelligenceResponse core = baseIntelligenceService.getStudentIntelligence(studentId, actor);
        UserEntity student = userRepository.findById(studentId)
                .orElseThrow(() -> new ResourceNotFoundException("Student not found: " + studentId));

        SkillIntelligenceResponse skillIntel = knowledgeAndSkillService.computeAndGetSkillIntelligence(student);
        List<LearningEventDto> timeline = timelineService.getChronologicalTimeline(student, null);
        StreakStatsDto streak = timelineService.buildStreakStats(studentId, timeline);

        // Separate Assignment Performance vs Quiz Performance accurately
        Map<Long, CourseAssessmentLinkEntity> linkByQuiz = assessmentLinkRepository.findAll().stream()
                .collect(Collectors.toMap(CourseAssessmentLinkEntity::getQuizId, l -> l, (a, b) -> a));
        List<QuizResultEntity> published = resultRepository.findByStudentIdAndResultStatus(studentId, ResultStatus.PUBLISHED);
        List<Double> quizOnlyScores = new ArrayList<>();
        List<Double> assignmentScores = new ArrayList<>();
        for (QuizResultEntity r : published) {
            CourseAssessmentLinkEntity link = linkByQuiz.get(r.getQuizId());
            if (link != null && link.getAssessmentRole() == CourseAssessmentRole.ASSIGNMENT) {
                assignmentScores.add(r.getPercentage());
            } else {
                quizOnlyScores.add(r.getPercentage());
            }
        }
        if (student.getEmail() != null) {
            for (SubmissionEntity sub : submissionRepository.findByEmailIgnoreCaseOrderByCreatedAtDesc(student.getEmail())) {
                if (sub.getScore() != null) {
                    assignmentScores.add(Math.min(100.0, sub.getScore().doubleValue()));
                }
            }
        }
        double quizAvg = quizOnlyScores.isEmpty() ? core.averageQuizScorePercent()
                : round1(quizOnlyScores.stream().mapToDouble(Double::doubleValue).average().orElse(0.0));
        double assignAvg = assignmentScores.isEmpty() ? 0.0
                : round1(assignmentScores.stream().mapToDouble(Double::doubleValue).average().orElse(0.0));

        int challengeProjectsCount = challengeSubmissionRepository.findByStudentIdOrderBySubmittedAtDesc(studentId).size();

        // Persist fresh active recommendations snapshot for the student
        recommendationRepository.deleteByStudentId(studentId);
        for (LearningRecommendationDto rec : core.personalizedPath()) {
            recommendationRepository.save(LearningRecommendationEntity.builder()
                    .studentId(studentId)
                    .recommendationType(rec.recommendationType())
                    .priority(rec.priority())
                    .title(rec.title())
                    .reason(rec.reason())
                    .targetRoute(rec.actionRoute())
                    .status("ACTIVE")
                    .build());
        }

        return new StudentHubOverviewResponse(
                studentId,
                student.getFullName(),
                student.getEmail(),
                core.overallReadinessScore(),
                core.averageCourseProgressPercent(),
                quizAvg,
                assignAvg,
                skillIntel.overallSkillIndex(),
                challengeProjectsCount,
                core.verifiedCertificatesCount(),
                streak,
                core.personalizedPath(),
                timeline.stream().limit(10).toList(),
                timelineService.buildWeeklyComparison(timeline),
                timelineService.buildMonthlyComparison(timeline),
                core
        );
    }

    public AdminHubGovernanceResponse getAdminHubGovernance(AuthenticatedUserPrincipal admin) {
        AiFeatureConfigDto aiConfig = governanceService.getAiConfigDto();
        List<LearningEventEntity> recentEvents = eventRepository.findTop50ByOrderByOccurredAtDesc();
        List<ChallengeSummaryDto> challenges = challengeArenaService.listChallengesForInstructor(admin);
        List<ChallengeSubmissionEntity> allSubs = challengeSubmissionRepository.findAll();

        List<CareerProfileEntity> careerProfiles = careerProfileRepository.findAll();
        double avgCareerReadiness = careerProfiles.isEmpty() ? 0.0
                : round1(careerProfiles.stream()
                        .filter(p -> p.getReadinessScore() != null)
                        .mapToDouble(CareerProfileEntity::getReadinessScore)
                        .average().orElse(0.0));

        // Course performance stats across all courses
        List<CourseEntity> courses = courseRepository.findAllWithCategory();
        List<CourseProgressEntity> allProgress = courseProgressRepository.findAll();
        Map<Long, List<CourseProgressEntity>> progByCourse = allProgress.stream()
                .collect(Collectors.groupingBy(CourseProgressEntity::getCourseId));
        Map<Long, QuizEntity> quizMap = quizRepository.findAll().stream()
                .collect(Collectors.toMap(QuizEntity::getId, q -> q));
        Map<Long, List<QuizResultEntity>> resultsByCourse = new HashMap<>();
        for (QuizResultEntity r : resultRepository.findAll()) {
            if (r.getResultStatus() != ResultStatus.PUBLISHED) continue;
            QuizEntity q = quizMap.get(r.getQuizId());
            if (q != null && q.getCourseId() != null) {
                resultsByCourse.computeIfAbsent(q.getCourseId(), k -> new ArrayList<>()).add(r);
            }
        }

        List<CoursePerformanceStatDto> courseStats = new ArrayList<>();
        for (CourseEntity c : courses) {
            long enrolled = enrollmentRepository.countByCourseIdAndEnrollmentStatusIn(
                    c.getId(), List.of(EnrollmentStatus.ENROLLED, EnrollmentStatus.COMPLETED));
            double avgProg = round1(progByCourse.getOrDefault(c.getId(), List.of()).stream()
                    .mapToDouble(p -> p.getProgressPercent() != null ? p.getProgressPercent() : 0.0)
                    .average().orElse(0.0));
            double avgQuiz = round1(resultsByCourse.getOrDefault(c.getId(), List.of()).stream()
                    .mapToDouble(QuizResultEntity::getPercentage)
                    .average().orElse(0.0));
            courseStats.add(new CoursePerformanceStatDto(
                    c.getId(),
                    c.getTitle(),
                    c.getCategory() != null ? c.getCategory().getName() : "General",
                    c.getCourseStatus().name(),
                    enrolled,
                    avgProg,
                    avgQuiz
            ));
        }

        // Teacher activity summary
        List<UserEntity> teachers = userRepository.findAll().stream()
                .filter(u -> u.getRole() == Role.TEACHER)
                .toList();
        List<ChallengeEntity> allChallengeEntities = challengeRepository.findAll();
        List<TeacherActivityStatDto> teacherStats = teachers.stream().map(t -> {
            int cCount = (int) courses.stream().filter(c -> Objects.equals(c.getCreatorId(), t.getId())).count();
            int qCount = (int) quizMap.values().stream().filter(q -> Objects.equals(q.getTeacherId(), t.getId())).count();
            int chCount = (int) allChallengeEntities.stream().filter(ch -> Objects.equals(ch.getCreatedById(), t.getId())).count();
            int revCount = (int) allSubs.stream().filter(s -> Objects.equals(s.getEvaluatedById(), t.getId())).count();
            return new TeacherActivityStatDto(t.getId(), t.getFullName(), t.getEmail(), cCount, qCount, chCount, revCount);
        }).toList();

        List<LearningEventDto> eventDtos = recentEvents.stream().limit(25).map(e -> new LearningEventDto(
                e.getId(), e.getEventType(), e.getTitle(), e.getDescription(),
                e.getCourseId(), e.getReferenceId(), e.getScoreOrProgress(), e.getMinutesSpent(), e.getOccurredAt()
        )).toList();

        List<AuditLogSummaryDto> audits = auditLogService.listLogs(0, 30).getContent().stream().map(a -> new AuditLogSummaryDto(
                a.getId(), a.getActorEmail(), a.getActorRole(), a.getAction(),
                a.getEntityType(), a.getEntityId(), a.getDetails(), a.getCreatedAt()
        )).toList();

        return new AdminHubGovernanceResponse(
                aiConfig,
                eventRepository.count(),
                conversationRepository.count(),
                messageRepository.count(),
                allChallengeEntities.size(),
                allSubs.size(),
                avgCareerReadiness,
                challenges,
                eventDtos,
                courseStats,
                teacherStats,
                audits
        );
    }

    private double round1(double v) {
        return Math.round(v * 10.0) / 10.0;
    }
}
