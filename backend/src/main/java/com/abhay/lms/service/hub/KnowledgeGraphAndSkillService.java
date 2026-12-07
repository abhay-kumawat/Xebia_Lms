package com.abhay.lms.service.hub;

import com.abhay.lms.dto.hub.HubDtos.*;
import com.abhay.lms.entity.auth.Role;
import com.abhay.lms.entity.auth.UserEntity;
import com.abhay.lms.entity.hub.*;
import com.abhay.lms.entity.learning.*;
import com.abhay.lms.exception.ResourceNotFoundException;
import com.abhay.lms.repository.*;
import com.abhay.lms.repository.hub.*;
import com.abhay.lms.security.AuthenticatedUserPrincipal;
import com.abhay.lms.service.AuditLogService;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class KnowledgeGraphAndSkillService {

    private final KnowledgeTopicRepository topicRepository;
    private final KnowledgeTopicEdgeRepository edgeRepository;
    private final StudentTopicMasteryRepository masteryRepository;
    private final SkillRepository skillRepository;
    private final StudentSkillRepository studentSkillRepository;
    private final SkillSnapshotRepository skillSnapshotRepository;
    private final CourseRepository courseRepository;
    private final ModuleRepository moduleRepository;
    private final CourseLessonRepository lessonRepository;
    private final CourseAssessmentLinkRepository assessmentLinkRepository;
    private final CourseEnrollmentRepository enrollmentRepository;
    private final CourseProgressRepository courseProgressRepository;
    private final LessonProgressRepository lessonProgressRepository;
    private final QuizRepository quizRepository;
    private final QuizAttemptRepository attemptRepository;
    private final QuizResultRepository resultRepository;
    private final EvaluationRecordRepository evaluationRepository;
    private final SubmissionRepository submissionRepository;
    private final ChallengeSubmissionRepository challengeSubmissionRepository;
    private final IssuedCertificateRepository certificateRepository;
    private final UserRepository userRepository;
    private final HubGovernanceService governanceService;
    private final AuditLogService auditLogService;

    public KnowledgeGraphAndSkillService(
            KnowledgeTopicRepository topicRepository,
            KnowledgeTopicEdgeRepository edgeRepository,
            StudentTopicMasteryRepository masteryRepository,
            SkillRepository skillRepository,
            StudentSkillRepository studentSkillRepository,
            SkillSnapshotRepository skillSnapshotRepository,
            CourseRepository courseRepository,
            ModuleRepository moduleRepository,
            CourseLessonRepository lessonRepository,
            CourseAssessmentLinkRepository assessmentLinkRepository,
            CourseEnrollmentRepository enrollmentRepository,
            CourseProgressRepository courseProgressRepository,
            LessonProgressRepository lessonProgressRepository,
            QuizRepository quizRepository,
            QuizAttemptRepository attemptRepository,
            QuizResultRepository resultRepository,
            EvaluationRecordRepository evaluationRepository,
            SubmissionRepository submissionRepository,
            ChallengeSubmissionRepository challengeSubmissionRepository,
            IssuedCertificateRepository certificateRepository,
            UserRepository userRepository,
            HubGovernanceService governanceService,
            AuditLogService auditLogService
    ) {
        this.topicRepository = topicRepository;
        this.edgeRepository = edgeRepository;
        this.masteryRepository = masteryRepository;
        this.skillRepository = skillRepository;
        this.studentSkillRepository = studentSkillRepository;
        this.skillSnapshotRepository = skillSnapshotRepository;
        this.courseRepository = courseRepository;
        this.moduleRepository = moduleRepository;
        this.lessonRepository = lessonRepository;
        this.assessmentLinkRepository = assessmentLinkRepository;
        this.enrollmentRepository = enrollmentRepository;
        this.courseProgressRepository = courseProgressRepository;
        this.lessonProgressRepository = lessonProgressRepository;
        this.quizRepository = quizRepository;
        this.attemptRepository = attemptRepository;
        this.resultRepository = resultRepository;
        this.evaluationRepository = evaluationRepository;
        this.submissionRepository = submissionRepository;
        this.challengeSubmissionRepository = challengeSubmissionRepository;
        this.certificateRepository = certificateRepository;
        this.userRepository = userRepository;
        this.governanceService = governanceService;
        this.auditLogService = auditLogService;
    }

    // ── Module 3: Knowledge Graph ─────────────────────────────────────────────

    @Transactional
    public void syncCourseTopicsIfMissing(CourseEntity course) {
        if (course == null || course.getId() == null) return;
        List<KnowledgeTopicEntity> existing = topicRepository.findByCourseIdOrderByOrderIndexAscIdAsc(course.getId());
        if (!existing.isEmpty()) {
            return;
        }
        String categoryName = course.getCategory() != null ? course.getCategory().getName() : "Core Engineering";
        String baseSkill = course.getPrimaryKeyword() != null && !course.getPrimaryKeyword().isBlank()
                ? course.getPrimaryKeyword()
                : categoryName;

        List<CourseLessonEntity> lessons = lessonRepository.findByCourseIdOrderByLessonOrderAscIdAsc(course.getId());
        List<CourseAssessmentLinkEntity> links = assessmentLinkRepository.findByCourseIdOrderByOrderIndexAscIdAsc(course.getId());
        Map<Long, QuizEntity> quizMap = quizRepository.findAll().stream().collect(Collectors.toMap(QuizEntity::getId, q -> q));

        List<KnowledgeTopicEntity> createdNodes = new ArrayList<>();
        int order = 1;
        for (CourseLessonEntity lesson : lessons) {
            if (!Boolean.TRUE.equals(lesson.getIsActive())) continue;
            String slug = "course-" + course.getId() + "-lesson-" + lesson.getId();
            KnowledgeTopicEntity node = topicRepository.findBySlug(slug).orElseGet(() ->
                    topicRepository.save(KnowledgeTopicEntity.builder()
                            .courseId(course.getId())
                            .moduleId(lesson.getModule() != null ? lesson.getModule().getId() : null)
                            .lessonId(lesson.getId())
                            .title(lesson.getTitle())
                            .slug(slug)
                            .categoryName(categoryName)
                            .skillTag(baseSkill)
                            .summary(lesson.getDescription() != null ? lesson.getDescription() : course.getShortDescription())
                            .orderIndex(createdNodes.size() + 1)
                            .createdById(course.getCreatorId())
                            .build()));
            createdNodes.add(node);
            order++;
        }

        for (CourseAssessmentLinkEntity link : links) {
            QuizEntity q = quizMap.get(link.getQuizId());
            if (q == null) continue;
            String slug = "course-" + course.getId() + "-quiz-" + q.getId();
            KnowledgeTopicEntity node = topicRepository.findBySlug(slug).orElseGet(() ->
                    topicRepository.save(KnowledgeTopicEntity.builder()
                            .courseId(course.getId())
                            .moduleId(link.getModuleId())
                            .quizId(q.getId())
                            .title(link.getTitleOverride() != null && !link.getTitleOverride().isBlank() ? link.getTitleOverride() : q.getTitle())
                            .slug(slug)
                            .categoryName(categoryName)
                            .skillTag(baseSkill)
                            .summary(q.getDescription() != null ? q.getDescription() : "Course mastery checkpoint assessment.")
                            .orderIndex(createdNodes.size() + 1)
                            .createdById(course.getCreatorId())
                            .build()));
            createdNodes.add(node);
        }

        // Create sequential prerequisite edges so every course starts with a connected knowledge map
        for (int i = 1; i < createdNodes.size(); i++) {
            KnowledgeTopicEntity prev = createdNodes.get(i - 1);
            KnowledgeTopicEntity curr = createdNodes.get(i);
            if (edgeRepository.findByPrerequisiteTopicIdAndTargetTopicId(prev.getId(), curr.getId()).isEmpty()) {
                edgeRepository.save(KnowledgeTopicEdgeEntity.builder()
                        .prerequisiteTopic(prev)
                        .targetTopic(curr)
                        .relationType("PREREQUISITE")
                        .weight(1.0)
                        .build());
            }
        }
    }

    @Transactional
    public KnowledgeGraphResponse getStudentKnowledgeGraph(Long studentId, Long filterCourseId) {
        AiFeatureConfigEntity cfg = governanceService.getOrCreateAiConfig();
        if (!Boolean.TRUE.equals(cfg.getKnowledgeGraphEnabled())) {
            throw new AccessDeniedException("Knowledge Graph has been disabled by platform administrator.");
        }

        List<CourseEnrollmentEntity> enrollments = enrollmentRepository.findByStudentIdAndEnrollmentStatusIn(
                studentId, List.of(EnrollmentStatus.ENROLLED, EnrollmentStatus.COMPLETED));
        Set<Long> accessibleCourseIds = enrollments.stream().map(CourseEnrollmentEntity::getCourseId).collect(Collectors.toCollection(LinkedHashSet::new));

        Map<Long, CourseEntity> courseMap = courseRepository.findAllWithCategory().stream()
                .collect(Collectors.toMap(CourseEntity::getId, c -> c));

        // Also include courses where the student took a quiz
        List<QuizResultEntity> publishedResults = resultRepository.findByStudentIdAndResultStatus(studentId, ResultStatus.PUBLISHED);
        Map<Long, QuizEntity> quizMap = quizRepository.findAll().stream().collect(Collectors.toMap(QuizEntity::getId, q -> q));
        for (QuizResultEntity r : publishedResults) {
            QuizEntity q = quizMap.get(r.getQuizId());
            if (q != null && q.getCourseId() != null) {
                accessibleCourseIds.add(q.getCourseId());
            }
        }
        if (filterCourseId != null && courseMap.containsKey(filterCourseId)) {
            CourseEntity target = courseMap.get(filterCourseId);
            if (target.getCourseStatus() == CourseStatus.PUBLISHED || accessibleCourseIds.contains(filterCourseId)) {
                accessibleCourseIds = Set.of(filterCourseId);
            }
        }

        for (Long cid : accessibleCourseIds) {
            syncCourseTopicsIfMissing(courseMap.get(cid));
        }

        List<KnowledgeTopicEntity> topics = accessibleCourseIds.isEmpty()
                ? topicRepository.findAll().stream().limit(25).toList()
                : topicRepository.findByCourseIdInOrderByOrderIndexAscIdAsc(new ArrayList<>(accessibleCourseIds));

        Map<Long, LessonProgressEntity> lpByLesson = lessonProgressRepository.findByStudentId(studentId).stream()
                .collect(Collectors.toMap(LessonProgressEntity::getLessonId, lp -> lp, (a, b) -> a));
        Map<Long, List<QuizResultEntity>> resultsByQuiz = publishedResults.stream()
                .collect(Collectors.groupingBy(QuizResultEntity::getQuizId));
        Map<Long, CourseProgressEntity> cpByCourse = courseProgressRepository.findByStudentId(studentId).stream()
                .collect(Collectors.toMap(CourseProgressEntity::getCourseId, cp -> cp, (a, b) -> a));

        List<Long> topicIds = topics.stream().map(KnowledgeTopicEntity::getId).toList();
        List<KnowledgeTopicEdgeEntity> edges = topicIds.isEmpty()
                ? List.of()
                : edgeRepository.findByPrerequisiteTopicIdInOrTargetTopicIdIn(topicIds, topicIds);

        Map<Long, List<Long>> prereqMap = new HashMap<>();
        for (KnowledgeTopicEdgeEntity e : edges) {
            prereqMap.computeIfAbsent(e.getTargetTopic().getId(), k -> new ArrayList<>())
                    .add(e.getPrerequisiteTopic().getId());
        }

        Map<Long, StudentTopicMasteryEntity> masteryMap = masteryRepository.findByStudentId(studentId).stream()
                .collect(Collectors.toMap(m -> m.getTopic().getId(), m -> m, (a, b) -> a));

        Map<Long, TopicMasteryState> computedStates = new HashMap<>();
        List<KnowledgeNodeDto> nodeDtos = new ArrayList<>();
        int mastered = 0, inProg = 0, needsImp = 0, notStarted = 0;

        for (KnowledgeTopicEntity topic : topics) {
            TopicMasteryState state = TopicMasteryState.NOT_STARTED;
            double score = 0.0;
            String notes = "Not started yet";

            if (topic.getQuizId() != null) {
                List<QuizResultEntity> qRes = resultsByQuiz.getOrDefault(topic.getQuizId(), List.of());
                if (!qRes.isEmpty()) {
                    score = round1(qRes.stream().mapToDouble(QuizResultEntity::getPercentage).max().orElse(0.0));
                    boolean anyPassed = qRes.stream().anyMatch(r -> Boolean.TRUE.equals(r.getPassed()));
                    if (score >= 75.0 && anyPassed) {
                        state = TopicMasteryState.MASTERED;
                        notes = String.format(Locale.US, "Quiz passed at %.1f%%", score);
                    } else if (score >= 55.0) {
                        state = TopicMasteryState.IN_PROGRESS;
                        notes = String.format(Locale.US, "Quiz score %.1f%% — practice to reach 75%% mastery", score);
                    } else {
                        state = TopicMasteryState.NEEDS_IMPROVEMENT;
                        notes = String.format(Locale.US, "Quiz score %.1f%% — weak concept detected", score);
                    }
                }
            } else if (topic.getLessonId() != null) {
                LessonProgressEntity lp = lpByLesson.get(topic.getLessonId());
                if (lp != null) {
                    if (Boolean.TRUE.equals(lp.getCompleted())) {
                        state = TopicMasteryState.MASTERED;
                        score = 100.0;
                        notes = "Lesson completed";
                    } else {
                        state = TopicMasteryState.IN_PROGRESS;
                        score = 50.0;
                        notes = "Lesson in progress";
                    }
                }
            } else if (topic.getCourseId() != null) {
                CourseProgressEntity cp = cpByCourse.get(topic.getCourseId());
                if (cp != null && cp.getProgressPercent() != null && cp.getProgressPercent() > 0) {
                    score = round1(cp.getProgressPercent());
                    state = score >= 80.0 ? TopicMasteryState.MASTERED : TopicMasteryState.IN_PROGRESS;
                    notes = String.format(Locale.US, "Course progress %.1f%%", score);
                }
            }

            // Also check persisted topic mastery if higher/manual
            StudentTopicMasteryEntity stm = masteryMap.getOrDefault(topic.getId(),
                    StudentTopicMasteryEntity.builder().studentId(studentId).topic(topic).build());
            stm.setMasteryState(state);
            stm.setMasteryScore(score);
            stm.setEvidenceNotes(notes);
            masteryRepository.save(stm);

            computedStates.put(topic.getId(), state);
            switch (state) {
                case MASTERED -> mastered++;
                case IN_PROGRESS -> inProg++;
                case NEEDS_IMPROVEMENT -> needsImp++;
                case NOT_STARTED -> notStarted++;
            }

            CourseEntity c = topic.getCourseId() != null ? courseMap.get(topic.getCourseId()) : null;
            String lessonRoute = topic.getCourseId() != null
                    ? "/student/courses/" + topic.getCourseId() + "/learn" + (topic.getLessonId() != null ? "?lessonId=" + topic.getLessonId() : "")
                    : null;
            String quizRoute = topic.getQuizId() != null
                    ? "/student/quiz/run?quizId=" + topic.getQuizId()
                    : "/student/assessments";

            nodeDtos.add(new KnowledgeNodeDto(
                    topic.getId(),
                    topic.getCourseId(),
                    c != null ? c.getTitle() : topic.getCategoryName(),
                    topic.getModuleId(),
                    topic.getLessonId(),
                    topic.getQuizId(),
                    topic.getTitle(),
                    topic.getSlug(),
                    topic.getCategoryName(),
                    topic.getSkillTag(),
                    topic.getSummary(),
                    state,
                    score,
                    notes,
                    lessonRoute,
                    topic.getQuizId() != null ? quizRoute : null,
                    prereqMap.getOrDefault(topic.getId(), List.of())
            ));
        }

        // Recommend prerequisite topics for any weak / blocked concept
        Map<Long, KnowledgeNodeDto> nodeById = nodeDtos.stream().collect(Collectors.toMap(KnowledgeNodeDto::id, n -> n));
        List<PrerequisiteRecommendationDto> prereqRecs = new ArrayList<>();
        for (KnowledgeTopicEdgeEntity e : edges) {
            KnowledgeNodeDto target = nodeById.get(e.getTargetTopic().getId());
            KnowledgeNodeDto prereq = nodeById.get(e.getPrerequisiteTopic().getId());
            if (target == null || prereq == null) continue;
            if ((target.masteryState() == TopicMasteryState.NEEDS_IMPROVEMENT || target.masteryState() == TopicMasteryState.IN_PROGRESS)
                    && prereq.masteryState() != TopicMasteryState.MASTERED) {
                prereqRecs.add(new PrerequisiteRecommendationDto(
                        target.id(),
                        target.title(),
                        prereq.id(),
                        prereq.title(),
                        prereq.masteryState(),
                        String.format("Strengthen prerequisite '%s' (%s) before advancing '%s'.",
                                prereq.title(), prereq.masteryState().name().replace('_', ' '), target.title()),
                        prereq.lessonRoute() != null ? prereq.lessonRoute() : prereq.quizRoute()
                ));
            }
        }

        List<KnowledgeEdgeDto> edgeDtos = edges.stream()
                .filter(e -> nodeById.containsKey(e.getPrerequisiteTopic().getId()) && nodeById.containsKey(e.getTargetTopic().getId()))
                .map(e -> new KnowledgeEdgeDto(
                        e.getId(),
                        e.getPrerequisiteTopic().getId(),
                        e.getPrerequisiteTopic().getTitle(),
                        e.getTargetTopic().getId(),
                        e.getTargetTopic().getTitle(),
                        e.getRelationType()
                ))
                .toList();

        return new KnowledgeGraphResponse(nodeDtos, edgeDtos, mastered, inProg, needsImp, notStarted, prereqRecs);
    }

    public KnowledgeGraphResponse getCourseKnowledgeGraphForInstructor(Long courseId, AuthenticatedUserPrincipal actor) {
        CourseEntity course = courseRepository.findById(courseId)
                .orElseThrow(() -> new ResourceNotFoundException("Course not found: " + courseId));
        if (actor.role() == Role.TEACHER && !Objects.equals(course.getCreatorId(), actor.id())) {
            throw new AccessDeniedException("You do not manage this course.");
        }
        syncCourseTopicsIfMissing(course);
        List<KnowledgeTopicEntity> topics = topicRepository.findByCourseIdOrderByOrderIndexAscIdAsc(courseId);
        List<Long> topicIds = topics.stream().map(KnowledgeTopicEntity::getId).toList();
        List<KnowledgeTopicEdgeEntity> edges = topicIds.isEmpty()
                ? List.of()
                : edgeRepository.findByPrerequisiteTopicIdInOrTargetTopicIdIn(topicIds, topicIds);

        Map<Long, List<Long>> prereqMap = new HashMap<>();
        for (KnowledgeTopicEdgeEntity e : edges) {
            prereqMap.computeIfAbsent(e.getTargetTopic().getId(), k -> new ArrayList<>())
                    .add(e.getPrerequisiteTopic().getId());
        }

        List<KnowledgeNodeDto> nodes = topics.stream()
                .map(t -> new KnowledgeNodeDto(
                        t.getId(), t.getCourseId(), course.getTitle(), t.getModuleId(), t.getLessonId(), t.getQuizId(),
                        t.getTitle(), t.getSlug(), t.getCategoryName(), t.getSkillTag(), t.getSummary(),
                        TopicMasteryState.IN_PROGRESS, 0.0, "Instructor graph node",
                        null, null, prereqMap.getOrDefault(t.getId(), List.of())
                )).toList();

        List<KnowledgeEdgeDto> edgeDtos = edges.stream()
                .map(e -> new KnowledgeEdgeDto(
                        e.getId(), e.getPrerequisiteTopic().getId(), e.getPrerequisiteTopic().getTitle(),
                        e.getTargetTopic().getId(), e.getTargetTopic().getTitle(), e.getRelationType()
                )).toList();

        return new KnowledgeGraphResponse(nodes, edgeDtos, 0, nodes.size(), 0, 0, List.of());
    }

    @Transactional
    public KnowledgeNodeDto createTopicNode(CreateKnowledgeTopicRequest req, AuthenticatedUserPrincipal actor) {
        if (req.title() == null || req.title().isBlank()) {
            throw new IllegalArgumentException("Topic title is required");
        }
        CourseEntity course = req.courseId() != null ? courseRepository.findById(req.courseId()).orElse(null) : null;
        if (course != null && actor.role() == Role.TEACHER && !Objects.equals(course.getCreatorId(), actor.id())) {
            throw new AccessDeniedException("You can only add Knowledge Graph topics to your own courses.");
        }
        String slug = ("topic-" + (req.courseId() != null ? req.courseId() + "-" : "") + req.title() + "-" + UUID.randomUUID().toString().substring(0, 6))
                .toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9-]+", "-");
        KnowledgeTopicEntity saved = topicRepository.save(KnowledgeTopicEntity.builder()
                .courseId(req.courseId())
                .moduleId(req.moduleId())
                .lessonId(req.lessonId())
                .quizId(req.quizId())
                .title(req.title().trim())
                .slug(slug)
                .categoryName(req.categoryName() != null ? req.categoryName().trim() : (course != null && course.getCategory() != null ? course.getCategory().getName() : "Core Engineering"))
                .skillTag(req.skillTag() != null ? req.skillTag().trim() : (course != null ? course.getTitle() : req.title().trim()))
                .summary(req.summary())
                .createdById(actor.id())
                .build());

        if (req.prerequisiteTopicId() != null) {
            KnowledgeTopicEntity prereq = topicRepository.findById(req.prerequisiteTopicId())
                    .orElseThrow(() -> new ResourceNotFoundException("Prerequisite topic not found"));
            edgeRepository.save(KnowledgeTopicEdgeEntity.builder()
                    .prerequisiteTopic(prereq)
                    .targetTopic(saved)
                    .relationType("PREREQUISITE")
                    .weight(1.0)
                    .build());
        }
        auditLogService.log(actor, "CREATE_KNOWLEDGE_TOPIC", "KnowledgeTopic", String.valueOf(saved.getId()), saved.getTitle());
        return new KnowledgeNodeDto(
                saved.getId(), saved.getCourseId(), course != null ? course.getTitle() : saved.getCategoryName(),
                saved.getModuleId(), saved.getLessonId(), saved.getQuizId(), saved.getTitle(), saved.getSlug(),
                saved.getCategoryName(), saved.getSkillTag(), saved.getSummary(), TopicMasteryState.NOT_STARTED, 0.0,
                "Created topic node", null, null,
                req.prerequisiteTopicId() != null ? List.of(req.prerequisiteTopicId()) : List.of()
        );
    }

    @Transactional
    public KnowledgeEdgeDto createTopicEdge(CreateKnowledgeEdgeRequest req, AuthenticatedUserPrincipal actor) {
        if (Objects.equals(req.prerequisiteTopicId(), req.targetTopicId())) {
            throw new IllegalArgumentException("A topic cannot be a prerequisite of itself.");
        }
        KnowledgeTopicEntity prereq = topicRepository.findById(req.prerequisiteTopicId())
                .orElseThrow(() -> new ResourceNotFoundException("Prerequisite topic not found"));
        KnowledgeTopicEntity target = topicRepository.findById(req.targetTopicId())
                .orElseThrow(() -> new ResourceNotFoundException("Target topic not found"));
        KnowledgeTopicEdgeEntity edge = edgeRepository.findByPrerequisiteTopicIdAndTargetTopicId(prereq.getId(), target.getId())
                .orElseGet(() -> edgeRepository.save(KnowledgeTopicEdgeEntity.builder()
                        .prerequisiteTopic(prereq)
                        .targetTopic(target)
                        .relationType(req.relationType() != null && !req.relationType().isBlank() ? req.relationType() : "PREREQUISITE")
                        .weight(1.0)
                        .build()));
        auditLogService.log(actor, "LINK_KNOWLEDGE_EDGE", "KnowledgeTopicEdge", String.valueOf(edge.getId()),
                prereq.getTitle() + " -> " + target.getTitle());
        return new KnowledgeEdgeDto(edge.getId(), prereq.getId(), prereq.getTitle(), target.getId(), target.getTitle(), edge.getRelationType());
    }

    // ── Module 4: Skill Intelligence (Multi-Source Evidence) ──────────────────

    @Transactional
    public SkillIntelligenceResponse computeAndGetSkillIntelligence(UserEntity student) {
        Long studentId = student.getId();
        Map<Long, CourseEntity> courseMap = courseRepository.findAllWithCategory().stream()
                .collect(Collectors.toMap(CourseEntity::getId, c -> c));
        List<CourseEnrollmentEntity> enrollments = enrollmentRepository.findByStudentIdAndEnrollmentStatusIn(
                studentId, List.of(EnrollmentStatus.ENROLLED, EnrollmentStatus.COMPLETED));
        Map<Long, CourseProgressEntity> cpByCourse = courseProgressRepository.findByStudentId(studentId).stream()
                .collect(Collectors.toMap(CourseProgressEntity::getCourseId, cp -> cp, (a, b) -> a));

        List<QuizResultEntity> publishedResults = resultRepository.findByStudentIdAndResultStatus(studentId, ResultStatus.PUBLISHED);
        Map<Long, QuizEntity> quizMap = quizRepository.findAll().stream().collect(Collectors.toMap(QuizEntity::getId, q -> q));
        Map<Long, CourseAssessmentLinkEntity> linkByQuiz = assessmentLinkRepository.findAll().stream()
                .collect(Collectors.toMap(CourseAssessmentLinkEntity::getQuizId, l -> l, (a, b) -> a));

        List<Long> attemptIds = publishedResults.stream().map(QuizResultEntity::getAttemptId).toList();
        Map<Long, EvaluationRecordEntity> evalByAttempt = attemptIds.isEmpty() ? Map.of() :
                evaluationRepository.findByAttemptIdIn(attemptIds).stream()
                        .collect(Collectors.toMap(EvaluationRecordEntity::getAttemptId, e -> e, (a, b) -> a));

        List<ChallengeSubmissionEntity> challenges = challengeSubmissionRepository.findByStudentIdOrderBySubmittedAtDesc(studentId);
        List<SubmissionEntity> legacySubmissions = student.getEmail() != null
                ? submissionRepository.findByEmailIgnoreCaseOrderByCreatedAtDesc(student.getEmail())
                : List.of();
        long validCertCount = certificateRepository.findByStudentIdOrderByIssuedAtDesc(studentId).stream()
                .filter(c -> c.getStatus() == CertificateStatus.VALID)
                .count();

        record SkillAccumulator(
                String name,
                String category,
                List<Double> courseScores,
                List<Double> quizScores,
                List<Double> assignmentScores,
                List<Double> projectScores,
                List<Double> evalScores
        ) {
            SkillAccumulator(String name, String category) {
                this(name, category, new ArrayList<>(), new ArrayList<>(), new ArrayList<>(), new ArrayList<>(), new ArrayList<>());
            }
        }

        Map<String, SkillAccumulator> accum = new LinkedHashMap<>();

        // 1. Course evidence
        for (CourseEnrollmentEntity en : enrollments) {
            CourseEntity c = courseMap.get(en.getCourseId());
            if (c == null) continue;
            CourseProgressEntity cp = cpByCourse.get(c.getId());
            double pct = cp != null && cp.getProgressPercent() != null ? cp.getProgressPercent() : 0.0;
            String skillName = resolvePrimarySkillName(c);
            String cat = c.getCategory() != null ? c.getCategory().getName() : "Technical";
            accum.computeIfAbsent(skillName, k -> new SkillAccumulator(k, cat)).courseScores().add(pct);
        }

        // 2. Quizzes, Assignments & Teacher Evaluation evidence
        for (QuizResultEntity r : publishedResults) {
            QuizEntity q = quizMap.get(r.getQuizId());
            CourseEntity c = (q != null && q.getCourseId() != null) ? courseMap.get(q.getCourseId()) : null;
            String skillName = c != null ? resolvePrimarySkillName(c)
                    : (q != null && q.getCourse() != null && !q.getCourse().isBlank() ? q.getCourse() : (q != null ? q.getTitle() : "Core Assessment"));
            String cat = (c != null && c.getCategory() != null) ? c.getCategory().getName() : "Assessment";
            SkillAccumulator bucket = accum.computeIfAbsent(skillName, k -> new SkillAccumulator(k, cat));

            CourseAssessmentLinkEntity link = linkByQuiz.get(r.getQuizId());
            if (link != null && link.getAssessmentRole() == CourseAssessmentRole.ASSIGNMENT) {
                bucket.assignmentScores().add(r.getPercentage());
            } else {
                bucket.quizScores().add(r.getPercentage());
            }
            EvaluationRecordEntity eval = evalByAttempt.get(r.getAttemptId());
            if (eval != null && (eval.getPublishedAt() != null || eval.getEvaluatedAt() != null)) {
                bucket.evalScores().add(r.getPercentage());
            }
        }

        // 3. Legacy Assignment submissions
        for (SubmissionEntity s : legacySubmissions) {
            if (s.getScore() != null) {
                String skillName = s.getAssessmentTitle();
                accum.computeIfAbsent(skillName, k -> new SkillAccumulator(k, "Assignments"))
                        .assignmentScores().add(Math.min(100.0, s.getScore().doubleValue()));
            }
        }

        // 4. Challenge Arena / Real-world Project evidence
        for (ChallengeSubmissionEntity cs : challenges) {
            if (cs.getStatus() == ChallengeSubmissionStatus.GRADED && cs.getScore() != null) {
                ChallengeEntity ch = cs.getChallenge();
                double maxScore = ch.getMaxScore() != null && ch.getMaxScore() > 0 ? ch.getMaxScore() : 100.0;
                double pct = round1((cs.getScore() * 100.0) / maxScore);
                List<String> tags = parseTags(ch.getSkillTags(), ch.getCategory());
                for (String tag : tags) {
                    SkillAccumulator bucket = accum.computeIfAbsent(tag, k -> new SkillAccumulator(k, ch.getCategory()));
                    bucket.projectScores().add(pct);
                    bucket.evalScores().add(pct);
                }
            }
        }

        List<SkillRadarPoint> points = new ArrayList<>();
        for (SkillAccumulator sa : accum.values()) {
            Double courseAvg = avgOrNull(sa.courseScores());
            Double quizAvg = avgOrNull(sa.quizScores());
            Double assignAvg = avgOrNull(sa.assignmentScores());
            Double projAvg = avgOrNull(sa.projectScores());
            Double evalAvg = avgOrNull(sa.evalScores());

            List<Double> components = new ArrayList<>();
            List<Double> weights = new ArrayList<>();
            if (quizAvg != null) { components.add(quizAvg); weights.add(0.35); }
            if (projAvg != null) { components.add(projAvg); weights.add(0.30); }
            if (assignAvg != null) { components.add(assignAvg); weights.add(0.20); }
            if (courseAvg != null) { components.add(courseAvg); weights.add(0.15); }
            if (evalAvg != null && quizAvg == null && projAvg == null) { components.add(evalAvg); weights.add(0.30); }

            double weightedScore = 0.0;
            double totalWeight = weights.stream().mapToDouble(Double::doubleValue).sum();
            if (totalWeight > 0) {
                for (int i = 0; i < components.size(); i++) {
                    weightedScore += components.get(i) * (weights.get(i) / totalWeight);
                }
            }
            weightedScore = round1(weightedScore);

            int evidenceCount = sa.courseScores().size() + sa.quizScores().size() + sa.assignmentScores().size() + sa.projectScores().size();
            String level = weightedScore >= 85.0 ? "EXPERT"
                    : weightedScore >= 75.0 ? "PROFICIENT"
                    : weightedScore >= 55.0 ? "INTERMEDIATE"
                    : "FOUNDATIONAL";

            List<String> parts = new ArrayList<>();
            if (courseAvg != null) parts.add("Courses " + courseAvg + "%");
            if (quizAvg != null) parts.add("Quizzes " + quizAvg + "%");
            if (assignAvg != null) parts.add("Assignments " + assignAvg + "%");
            if (projAvg != null) parts.add("Projects " + projAvg + "%");
            if (evalAvg != null) parts.add("Evaluations " + evalAvg + "%");
            String summary = parts.isEmpty() ? "Enrolled baseline" : String.join(" · ", parts);

            // Persist in skills & student_skills
            String slug = sa.name().toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "-");
            SkillEntity skillEntity = skillRepository.findBySlug(slug).orElseGet(() ->
                    skillRepository.save(SkillEntity.builder()
                            .name(sa.name())
                            .slug(slug)
                            .category(sa.category())
                            .build()));
            StudentSkillEntity ss = studentSkillRepository.findByStudentIdAndSkillId(studentId, skillEntity.getId())
                    .orElseGet(() -> StudentSkillEntity.builder().studentId(studentId).skill(skillEntity).build());
            ss.setProficiencyScore(weightedScore);
            ss.setProficiencyLevel(level);
            ss.setEvidenceCount(evidenceCount);
            ss.setCourseEvidenceScore(courseAvg);
            ss.setQuizEvidenceScore(quizAvg);
            ss.setAssignmentEvidenceScore(assignAvg);
            ss.setProjectEvidenceScore(projAvg);
            ss.setEvaluationEvidenceScore(evalAvg);
            ss.setEvidenceSummary(summary);
            studentSkillRepository.save(ss);

            points.add(new SkillRadarPoint(
                    sa.name(), sa.category(), weightedScore, level, evidenceCount,
                    courseAvg, quizAvg, assignAvg, projAvg, evalAvg, summary
            ));
        }

        points.sort(Comparator.comparingDouble(SkillRadarPoint::scorePercent).reversed());
        List<SkillRadarPoint> strengths = points.stream().filter(p -> p.scorePercent() >= 75.0).toList();
        List<SkillRadarPoint> weaknesses = points.stream()
                .filter(p -> p.scorePercent() < 75.0)
                .sorted(Comparator.comparingDouble(SkillRadarPoint::scorePercent))
                .toList();

        double overallSkillIndex = points.isEmpty() ? 0.0
                : round1(points.stream().mapToDouble(SkillRadarPoint::scorePercent).average().orElse(0.0));

        // Build Skill Development Timeline (merge persisted snapshots + chronological quiz/challenge milestones)
        List<SkillSnapshotDto> timeline = new ArrayList<>();
        for (SkillSnapshotEntity snap : skillSnapshotRepository.findByStudentIdOrderByRecordedAtAsc(studentId)) {
            timeline.add(new SkillSnapshotDto(snap.getSkillName(), snap.getScorePercent(), snap.getSourceType(), snap.getSourceTitle(), snap.getRecordedAt()));
        }
        if (timeline.isEmpty()) {
            for (QuizResultEntity r : publishedResults) {
                QuizEntity q = quizMap.get(r.getQuizId());
                CourseEntity c = (q != null && q.getCourseId() != null) ? courseMap.get(q.getCourseId()) : null;
                String sName = c != null ? resolvePrimarySkillName(c) : (q != null ? q.getTitle() : "Quiz Skill");
                LocalDateTime ts = r.getPublishedAt() != null ? r.getPublishedAt() : LocalDateTime.now();
                timeline.add(new SkillSnapshotDto(sName, round1(r.getPercentage()), "QUIZ", q != null ? q.getTitle() : "Quiz", ts));
            }
            for (ChallengeSubmissionEntity cs : challenges) {
                if (cs.getStatus() == ChallengeSubmissionStatus.GRADED && cs.getScore() != null) {
                    double maxScore = cs.getChallenge().getMaxScore() != null && cs.getChallenge().getMaxScore() > 0 ? cs.getChallenge().getMaxScore() : 100.0;
                    timeline.add(new SkillSnapshotDto(
                            parseTags(cs.getChallenge().getSkillTags(), cs.getChallenge().getCategory()).get(0),
                            round1((cs.getScore() * 100.0) / maxScore),
                            "CHALLENGE",
                            cs.getChallenge().getTitle(),
                            cs.getEvaluatedAt() != null ? cs.getEvaluatedAt() : cs.getSubmittedAt()
                    ));
                }
            }
            timeline.sort(Comparator.comparing(SkillSnapshotDto::recordedAt, Comparator.nullsLast(Comparator.naturalOrder())));
        }

        return new SkillIntelligenceResponse(overallSkillIndex, points, strengths, weaknesses, timeline, (int) validCertCount);
    }

    private String resolvePrimarySkillName(CourseEntity c) {
        if (c.getPrimaryKeyword() != null && !c.getPrimaryKeyword().isBlank()) {
            return c.getPrimaryKeyword().trim();
        }
        if (c.getCategory() != null && c.getCategory().getName() != null && !c.getCategory().getName().isBlank()) {
            return c.getCategory().getName().trim();
        }
        return c.getTitle();
    }

    private List<String> parseTags(String csv, String fallback) {
        if (csv != null && !csv.isBlank()) {
            List<String> tags = Arrays.stream(csv.split(","))
                    .map(String::trim)
                    .filter(s -> !s.isBlank())
                    .toList();
            if (!tags.isEmpty()) return tags;
        }
        return List.of(fallback != null && !fallback.isBlank() ? fallback : "Applied Project");
    }

    private Double avgOrNull(List<Double> values) {
        if (values == null || values.isEmpty()) return null;
        return round1(values.stream().mapToDouble(Double::doubleValue).average().orElse(0.0));
    }

    private double round1(double v) {
        return Math.round(v * 10.0) / 10.0;
    }
}
