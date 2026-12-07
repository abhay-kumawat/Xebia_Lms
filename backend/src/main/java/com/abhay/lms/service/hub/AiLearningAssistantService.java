package com.abhay.lms.service.hub;

import com.abhay.lms.dto.hub.HubDtos.*;
import com.abhay.lms.entity.auth.Role;
import com.abhay.lms.entity.hub.*;
import com.abhay.lms.entity.learning.*;
import com.abhay.lms.exception.ResourceNotFoundException;
import com.abhay.lms.repository.*;
import com.abhay.lms.repository.hub.*;
import com.abhay.lms.security.AuthenticatedUserPrincipal;
import com.abhay.lms.service.AuditLogService;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class AiLearningAssistantService {

    private final AiConversationRepository conversationRepository;
    private final AiMessageRepository messageRepository;
    private final CourseRepository courseRepository;
    private final ModuleRepository moduleRepository;
    private final CourseLessonRepository lessonRepository;
    private final LessonResourceRepository resourceRepository;
    private final CourseEnrollmentRepository enrollmentRepository;
    private final CourseAssessmentLinkRepository assessmentLinkRepository;
    private final QuizRepository quizRepository;
    private final QuizQuestionRepository questionRepository;
    private final KnowledgeTopicRepository topicRepository;
    private final KnowledgeTopicEdgeRepository edgeRepository;
    private final StudentTopicMasteryRepository masteryRepository;
    private final HubGovernanceService governanceService;
    private final HubLearningTimelineService timelineService;
    private final DocumentTextExtractor textExtractor;
    private final AuditLogService auditLogService;
    private final ObjectMapper objectMapper;

    public AiLearningAssistantService(
            AiConversationRepository conversationRepository,
            AiMessageRepository messageRepository,
            CourseRepository courseRepository,
            ModuleRepository moduleRepository,
            CourseLessonRepository lessonRepository,
            LessonResourceRepository resourceRepository,
            CourseEnrollmentRepository enrollmentRepository,
            CourseAssessmentLinkRepository assessmentLinkRepository,
            QuizRepository quizRepository,
            QuizQuestionRepository questionRepository,
            KnowledgeTopicRepository topicRepository,
            KnowledgeTopicEdgeRepository edgeRepository,
            StudentTopicMasteryRepository masteryRepository,
            HubGovernanceService governanceService,
            HubLearningTimelineService timelineService,
            DocumentTextExtractor textExtractor,
            AuditLogService auditLogService,
            ObjectMapper objectMapper
    ) {
        this.conversationRepository = conversationRepository;
        this.messageRepository = messageRepository;
        this.courseRepository = courseRepository;
        this.moduleRepository = moduleRepository;
        this.lessonRepository = lessonRepository;
        this.resourceRepository = resourceRepository;
        this.enrollmentRepository = enrollmentRepository;
        this.assessmentLinkRepository = assessmentLinkRepository;
        this.quizRepository = quizRepository;
        this.questionRepository = questionRepository;
        this.topicRepository = topicRepository;
        this.edgeRepository = edgeRepository;
        this.masteryRepository = masteryRepository;
        this.governanceService = governanceService;
        this.timelineService = timelineService;
        this.textExtractor = textExtractor;
        this.auditLogService = auditLogService;
        this.objectMapper = objectMapper;
    }

    public AiAssistantStateResponse getAssistantState(AuthenticatedUserPrincipal actor) {
        AiFeatureConfigEntity cfg = governanceService.getOrCreateAiConfig();
        List<AiConversationEntity> convs = conversationRepository.findByUserIdOrderByUpdatedAtDesc(actor.id());
        Map<Long, String> courseTitles = courseRepository.findAll().stream()
                .collect(Collectors.toMap(CourseEntity::getId, CourseEntity::getTitle, (a, b) -> a));

        List<AiConversationDto> dtos = convs.stream().map(c -> toDto(c, courseTitles.get(c.getCourseId()))).toList();
        int maxDaily = cfg.getMaxDailyAssistantQueries() != null ? cfg.getMaxDailyAssistantQueries() : 60;
        long usedToday = messageRepository.countBySenderAndCreatedAtAfter("USER", LocalDate.now().atStartOfDay());
        int remaining = Math.max(0, maxDaily - (int) usedToday);

        return new AiAssistantStateResponse(
                Boolean.TRUE.equals(cfg.getAssistantEnabled()),
                Boolean.TRUE.equals(cfg.getSocraticModeEnabled()),
                Boolean.TRUE.equals(cfg.getStrictLmsGrounding()),
                remaining,
                dtos
        );
    }

    @Transactional
    public AiConversationDto sendMessage(AiChatRequest req, AuthenticatedUserPrincipal actor) {
        AiFeatureConfigEntity cfg = governanceService.getOrCreateAiConfig();
        if (!Boolean.TRUE.equals(cfg.getAssistantEnabled())) {
            throw new AccessDeniedException("AI Learning Assistant is currently disabled by Administrator.");
        }
        AiAssistantMode mode = req.mode() != null ? req.mode() : AiAssistantMode.DOUBT;
        if (mode == AiAssistantMode.SOCRATIC && !Boolean.TRUE.equals(cfg.getSocraticModeEnabled())) {
            throw new AccessDeniedException("Socratic learning mode is currently disabled by Administrator.");
        }
        if (req.message() == null || req.message().trim().isEmpty()) {
            throw new IllegalArgumentException("Please enter a question or topic for the AI Learning Assistant.");
        }
        String userPrompt = req.message().trim();

        AiConversationEntity conv;
        if (req.conversationId() != null) {
            conv = conversationRepository.findById(req.conversationId())
                    .orElseThrow(() -> new ResourceNotFoundException("Conversation not found"));
            if (!Objects.equals(conv.getUserId(), actor.id()) && actor.role() != Role.ADMIN) {
                throw new AccessDeniedException("You cannot access another user's AI conversation.");
            }
            if (req.mode() != null) conv.setMode(mode);
            if (req.topicTitle() != null && !req.topicTitle().isBlank()) conv.setTopicTitle(req.topicTitle().trim());
        } else {
            String titlePreview = userPrompt.length() > 54 ? userPrompt.substring(0, 54) + "..." : userPrompt;
            conv = conversationRepository.save(AiConversationEntity.builder()
                    .userId(actor.id())
                    .courseId(req.courseId())
                    .topicTitle(req.topicTitle())
                    .mode(mode)
                    .title(titlePreview)
                    .build());
        }

        messageRepository.save(AiMessageEntity.builder()
                .conversation(conv)
                .sender("USER")
                .content(userPrompt)
                .build());

        Long effectiveCourseId = req.courseId() != null ? req.courseId() : conv.getCourseId();
        GroundedReply reply = generateGroundedReply(userPrompt, conv.getTopicTitle(), mode, effectiveCourseId, actor, Boolean.TRUE.equals(cfg.getStrictLmsGrounding()));

        messageRepository.save(AiMessageEntity.builder()
                .conversation(conv)
                .sender("ASSISTANT")
                .content(reply.answerText())
                .citationsJson(writeJsonSafe(reply.citations()))
                .practiceQuestionsJson(writeJsonSafe(reply.practiceQuestions()))
                .build());

        conv.setUpdatedAt(LocalDateTime.now());
        conversationRepository.save(conv);

        timelineService.recordEvent(
                actor.id(),
                LearningEventType.AI_STUDY_SESSION,
                "AI Study Session (" + mode.name().replace('_', ' ') + ")",
                userPrompt.length() > 140 ? userPrompt.substring(0, 140) : userPrompt,
                effectiveCourseId,
                "AI-CONV-" + conv.getId(),
                null,
                5
        );

        String courseTitle = effectiveCourseId != null
                ? courseRepository.findById(effectiveCourseId).map(CourseEntity::getTitle).orElse(null)
                : null;
        return toDto(conv, courseTitle);
    }

    private record GroundedReply(
            String answerText,
            List<ResourceCitation> citations,
            List<PracticeQuestionItem> practiceQuestions
    ) {}

    private GroundedReply generateGroundedReply(
            String query,
            String topicTitle,
            AiAssistantMode mode,
            Long courseId,
            AuthenticatedUserPrincipal actor,
            boolean strictGrounding
    ) {
        // Resolve accessible approved LMS courses
        List<CourseEntity> accessibleCourses = resolveAccessibleCourses(actor, courseId);
        if (courseId != null && accessibleCourses.isEmpty()) {
            throw new AccessDeniedException("You are not authorized to access materials for the selected course.");
        }

        Set<String> queryTokens = tokenize(query + " " + (topicTitle != null ? topicTitle : ""));

        record ScoredSnippet(
                int score,
                String sourceType,
                String title,
                String courseTitle,
                Long courseId,
                String snippet,
                String route
        ) {}

        List<ScoredSnippet> snippets = new ArrayList<>();
        Map<Long, String> courseTitleMap = new HashMap<>();

        for (CourseEntity course : accessibleCourses) {
            courseTitleMap.put(course.getId(), course.getTitle());
            String cCorpus = safe(course.getTitle()) + " " + safe(course.getShortDescription()) + " "
                    + safe(course.getDescription()) + " " + safe(course.getLearningOutcomes()) + " " + safe(course.getPrerequisites());
            int cScore = overlapScore(queryTokens, cCorpus) + (courseId != null && Objects.equals(course.getId(), courseId) ? 3 : 0);
            if (cScore > 0 || courseId != null) {
                snippets.add(new ScoredSnippet(
                        Math.max(1, cScore),
                        "COURSE",
                        course.getTitle(),
                        course.getTitle(),
                        course.getId(),
                        firstMeaningful(course.getLearningOutcomes(), course.getDescription(), course.getShortDescription()),
                        "/student/courses/" + course.getId()
                ));
            }

            List<ModuleEntity> mods = moduleRepository.findByCourseIdOrderByModuleOrderAscIdAsc(course.getId());
            for (ModuleEntity m : mods) {
                int mScore = overlapScore(queryTokens, safe(m.getTitle()) + " " + safe(m.getDescription()));
                if (mScore > 0 || courseId != null) {
                    snippets.add(new ScoredSnippet(
                            mScore + (courseId != null ? 1 : 0),
                            "MODULE",
                            m.getTitle(),
                            course.getTitle(),
                            course.getId(),
                            firstMeaningful(m.getDescription(), "Module in " + course.getTitle()),
                            "/student/courses/" + course.getId() + "/learn"
                    ));
                }
            }

            List<CourseLessonEntity> lessons = lessonRepository.findByCourseIdOrderByLessonOrderAscIdAsc(course.getId());
            for (CourseLessonEntity l : lessons) {
                if (!Boolean.TRUE.equals(l.getIsActive())) continue;
                String lCorpus = safe(l.getTitle()) + " " + safe(l.getDescription()) + " " + safe(l.getTextContent());
                int lScore = overlapScore(queryTokens, lCorpus);
                if (lScore > 0 || (courseId != null && (!safe(l.getTextContent()).isBlank() || !safe(l.getDescription()).isBlank()))) {
                    snippets.add(new ScoredSnippet(
                            lScore + (courseId != null ? 2 : 0),
                            "LESSON",
                            l.getTitle(),
                            course.getTitle(),
                            course.getId(),
                            firstMeaningful(l.getTextContent(), l.getDescription(), "Lesson material from " + course.getTitle()),
                            "/student/courses/" + course.getId() + "/learn?lessonId=" + l.getId()
                    ));
                }
            }

            for (LessonResourceEntity r : resourceRepository.findByCourseIdOrderByOrderIndexAscIdAsc(course.getId())) {
                int rScore = overlapScore(queryTokens, safe(r.getTitle()) + " " + r.getResourceType());
                if (rScore > 0) {
                    snippets.add(new ScoredSnippet(
                            rScore + 1,
                            "RESOURCE",
                            r.getTitle(),
                            course.getTitle(),
                            course.getId(),
                            "Approved LMS resource (" + r.getResourceType() + "): " + r.getTitle(),
                            "/student/courses/" + course.getId() + "/learn?lessonId=" + r.getLesson().getId()
                    ));
                }
            }
        }

        // Also match Knowledge Graph nodes
        for (KnowledgeTopicEntity topic : topicRepository.findAll()) {
            if (!courseTitleMap.containsKey(topic.getCourseId())) continue;
            int tScore = overlapScore(queryTokens, safe(topic.getTitle()) + " " + safe(topic.getSummary()) + " " + safe(topic.getSkillTag()));
            if (tScore > 0) {
                String cTitle = courseTitleMap.getOrDefault(topic.getCourseId(), topic.getCategoryName());
                snippets.add(new ScoredSnippet(
                        tScore + 1,
                        "TOPIC",
                        topic.getTitle(),
                        cTitle,
                        topic.getCourseId(),
                        firstMeaningful(topic.getSummary(), "Knowledge Graph concept in " + cTitle),
                        "/student/intelligence?tab=knowledge-graph"
                ));
            }
        }

        snippets.sort(Comparator.comparingInt(ScoredSnippet::score).reversed());
        List<ScoredSnippet> top = snippets.stream().limit(4).toList();
        List<ResourceCitation> citations = top.stream()
                .map(s -> new ResourceCitation(s.sourceType(), s.title(), s.courseTitle(), s.route()))
                .distinct()
                .toList();

        boolean hasStrongMatch = top.stream().anyMatch(s -> s.score() >= 2);
        if (strictGrounding && top.isEmpty()) {
            return new GroundedReply(
                    "I could not find approved LMS course lessons or resources matching \"" + query + "\". "
                            + "To avoid inventing unverified information, please select an enrolled course context above or ask about a specific module, lesson, or concept covered in your LMS catalog.",
                    List.of(),
                    List.of()
            );
        }

        // Check weak concepts to guide Socratic / hint awareness
        List<StudentTopicMasteryEntity> weakMastery = masteryRepository.findByStudentId(actor.id()).stream()
                .filter(m -> m.getMasteryState() == TopicMasteryState.NEEDS_IMPROVEMENT || m.getMasteryState() == TopicMasteryState.IN_PROGRESS)
                .limit(2)
                .toList();

        List<PracticeQuestionItem> practiceItems = new ArrayList<>();
        StringBuilder answer = new StringBuilder();

        if (!hasStrongMatch && strictGrounding && courseId == null) {
            answer.append("Here are the closest approved LMS materials found across your accessible courses (no exact topic keyword match was detected):\n\n");
        }

        switch (mode) {
            case SUMMARY -> {
                answer.append("### Grounded Topic Summary\n");
                for (ScoredSnippet s : top) {
                    answer.append("- **").append(s.title()).append("** (").append(s.courseTitle()).append("): ")
                            .append(truncate(s.snippet(), 240)).append("\n");
                }
                answer.append("\n**Key Takeaway:** Review the cited lesson notes and confirm understanding with the Practice Questions mode.");
            }
            case SIMPLE_EXPLANATION -> {
                ScoredSnippet primary = top.get(0);
                answer.append("### Simple Breakdown: ").append(primary.title()).append("\n")
                        .append("From **").append(primary.courseTitle()).append("**:\n\n")
                        .append("1. **Core Idea:** ").append(truncate(primary.snippet(), 260)).append("\n")
                        .append("2. **Why it matters:** Mastering *").append(primary.title()).append("* unlocks downstream modules and quiz competencies in your Knowledge Graph.\n")
                        .append("3. **Recommended Next Check:** Open the linked lesson or switch to **Step-by-Step Hints** if working on an assessment.");
            }
            case STEP_HINTS -> {
                ScoredSnippet primary = top.get(0);
                answer.append("### Step-by-Step Guided Hints\n")
                        .append("Anchored in **").append(primary.title()).append("** (").append(primary.courseTitle()).append("):\n\n")
                        .append("- **Hint 1 (Identify):** Pinpoint the core mechanism described in *").append(primary.title()).append("*.\n")
                        .append("- **Hint 2 (Connect):** Review this verified context: \"").append(truncate(primary.snippet(), 180)).append("\"\n")
                        .append("- **Hint 3 (Verify):** Compare your solution against the prerequisites in your course module before checking the quiz or assignment.");
            }
            case SOCRATIC -> {
                ScoredSnippet primary = top.get(0);
                answer.append("### Socratic Learning Dialogue\n")
                        .append("Let's reason through **").append(primary.title()).append("** using your LMS material:\n\n")
                        .append("Based on the lesson excerpt (*\"").append(truncate(primary.snippet(), 150)).append("\"*):\n")
                        .append("1. What problem does **").append(primary.title()).append("** solve compared to doing it manually?\n")
                        .append("2. What happens in the system if this prerequisite step is misconfigured?\n");
                if (!weakMastery.isEmpty()) {
                    answer.append("\n*Note from your Learning Profile:* Strengthen **")
                            .append(weakMastery.get(0).getTopic().getTitle())
                            .append("** as you answer so your Knowledge Graph turns green.");
                }
            }
            case PRACTICE_QUESTIONS -> {
                practiceItems.addAll(buildGroundedPracticeQuestions(accessibleCourses, top));
                answer.append("### Grounded Practice Questions\n")
                        .append("Generated **").append(practiceItems.size())
                        .append(" self-check question(s)** strictly from approved LMS materials. Expand hints or reveal answers inline below.");
            }
            default -> { // DOUBT
                ScoredSnippet primary = top.get(0);
                answer.append("Based on approved LMS material in **").append(primary.courseTitle()).append("** (").append(primary.sourceType().toLowerCase(Locale.ROOT)).append(" *").append(primary.title()).append("*):\n\n")
                        .append(truncate(primary.snippet(), 340)).append("\n");
                if (top.size() > 1) {
                    answer.append("\n**Related Course Sections:**\n");
                    for (int i = 1; i < top.size(); i++) {
                        answer.append("- **").append(top.get(i).title()).append("**: ").append(truncate(top.get(i).snippet(), 130)).append("\n");
                    }
                }
            }
        }

        return new GroundedReply(answer.toString().trim(), citations, practiceItems);
    }

    private <T> List<PracticeQuestionItem> buildGroundedPracticeQuestions(List<CourseEntity> courses, List<?> matchedSnippets) {
        List<PracticeQuestionItem> items = new ArrayList<>();
        // Derive non-spoilers or safe concept check items from real course quizzes/lessons
        for (CourseEntity course : courses) {
            List<CourseAssessmentLinkEntity> links = assessmentLinkRepository.findByCourseIdOrderByOrderIndexAscIdAsc(course.getId());
            for (CourseAssessmentLinkEntity link : links) {
                List<QuizQuestionEntity> qs = questionRepository.findByQuizIdOrderByOrderIndexAscIdAsc(link.getQuizId());
                for (QuizQuestionEntity q : qs) {
                    if (items.size() >= 3) break;
                    if (q.getQuestionType() == QuestionType.MCQ && q.getOptions() != null && q.getOptions().size() >= 2) {
                        List<String> opts = q.getOptions().stream().map(QuizQuestionOptionEntity::getOptionText).toList();
                        String correct = q.getOptions().stream()
                                .filter(o -> Boolean.TRUE.equals(o.getIsCorrect()))
                                .map(QuizQuestionOptionEntity::getOptionText)
                                .findFirst().orElse(opts.get(0));
                        items.add(new PracticeQuestionItem(
                                q.getQuestion(),
                                opts,
                                correct,
                                q.getExplanation() != null && !q.getExplanation().isBlank()
                                        ? q.getExplanation()
                                        : "Verified from course assessment in " + course.getTitle(),
                                "Review the lessons in " + course.getTitle() + " before locking your choice."
                        ));
                    }
                }
            }
        }
        if (items.isEmpty() && !courses.isEmpty()) {
            CourseEntity c = courses.get(0);
            items.add(new PracticeQuestionItem(
                    "Which learning objective is directly emphasized in \"" + c.getTitle() + "\"?",
                    List.of(
                            firstMeaningful(c.getShortDescription(), c.getTitle() + " core architecture & workflow"),
                            "Unrelated legacy hardware assembly",
                            "Manual offline spreadsheet tracking only",
                            "None of the module concepts"
                    ),
                    firstMeaningful(c.getShortDescription(), c.getTitle() + " core architecture & workflow"),
                    "Grounded directly in the approved course syllabus for " + c.getTitle() + ".",
                    "Check the Step 1 summary & learning objectives of " + c.getTitle() + "."
            ));
        }
        return items;
    }

    // ── Module 8: Teacher AI-Assisted Content Studio ──────────────────────────

    @Transactional
    public TeacherGeneratedDraftDto generateDraftsFromMaterial(
            Long courseId,
            MultipartFile file,
            String notesText,
            boolean saveTopicsToGraph,
            AuthenticatedUserPrincipal actor
    ) throws IOException {
        AiFeatureConfigEntity cfg = governanceService.getOrCreateAiConfig();
        if (!Boolean.TRUE.equals(cfg.getTeacherContentAiEnabled())) {
            throw new AccessDeniedException("Teacher AI Content Studio is currently disabled by Administrator.");
        }
        CourseEntity course = courseRepository.findById(courseId)
                .orElseThrow(() -> new ResourceNotFoundException("Course not found: " + courseId));
        if (actor.role() == Role.TEACHER && !Objects.equals(course.getCreatorId(), actor.id())) {
            throw new AccessDeniedException("You can only upload materials to your own courses.");
        }

        String fileName = "Instructor Notes";
        String extracted = notesText != null ? notesText.trim() : "";
        if (file != null && !file.isEmpty()) {
            fileName = file.getOriginalFilename() != null ? file.getOriginalFilename() : "uploaded-material";
            String ext = fileName.contains(".") ? fileName.substring(fileName.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT) : "";
            if (!Set.of("pdf", "docx", "doc", "txt", "md", "csv").contains(ext)) {
                throw new IllegalArgumentException("Allowed material formats: PDF, DOCX, DOC, TXT, MD, CSV.");
            }
            if (file.getSize() > 15L * 1024 * 1024) {
                throw new IllegalArgumentException("Material file must not exceed 15 MB.");
            }
            String fileText = textExtractor.extractText(file);
            extracted = (extracted + "\n" + fileText).trim();
        }
        if (extracted.isBlank()) {
            throw new IllegalArgumentException("Please upload a readable course document or paste lesson notes.");
        }

        String[] words = extracted.split("\\s+");
        int wordCount = words.length;
        List<String> lines = Arrays.stream(extracted.split("\\r?\\n"))
                .map(String::trim)
                .filter(l -> l.length() >= 8)
                .limit(12)
                .toList();

        List<String> outlines = new ArrayList<>();
        for (int i = 0; i < Math.min(5, Math.max(1, lines.size())); i++) {
            String line = i < lines.size() ? truncate(lines.get(i), 90) : (course.getTitle() + " Core Walkthrough");
            outlines.add("Lesson " + (i + 1) + ": " + line);
        }

        List<String> detectedSkills = textExtractor.extractKnownSkills(extracted, List.of(course.getTitle()));
        List<String> suggestedTopics = new ArrayList<>(detectedSkills.stream().limit(4).toList());
        if (suggestedTopics.isEmpty() && !lines.isEmpty()) {
            suggestedTopics.add(truncate(lines.get(0), 60));
        }

        int savedCount = 0;
        if (saveTopicsToGraph) {
            KnowledgeTopicEntity previous = null;
            for (String t : suggestedTopics) {
                String slug = ("ai-" + courseId + "-" + t + "-" + UUID.randomUUID().toString().substring(0, 5))
                        .toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9-]+", "-");
                KnowledgeTopicEntity node = topicRepository.save(KnowledgeTopicEntity.builder()
                        .courseId(courseId)
                        .title(t)
                        .slug(slug)
                        .categoryName(course.getCategory() != null ? course.getCategory().getName() : "Course Material")
                        .skillTag(t)
                        .summary("Generated from instructor material: " + fileName)
                        .createdById(actor.id())
                        .build());
                if (previous != null && edgeRepository.findByPrerequisiteTopicIdAndTargetTopicId(previous.getId(), node.getId()).isEmpty()) {
                    edgeRepository.save(KnowledgeTopicEdgeEntity.builder()
                            .prerequisiteTopic(previous)
                            .targetTopic(node)
                            .relationType("PREREQUISITE")
                            .weight(1.0)
                            .build());
                }
                previous = node;
                savedCount++;
            }
        }

        List<PracticeQuestionItem> draftQuestions = new ArrayList<>();
        for (int i = 0; i < Math.min(3, suggestedTopics.size()); i++) {
            String topic = suggestedTopics.get(i);
            String snippet = i < lines.size() ? truncate(lines.get(i), 110) : "Applied mastery of " + topic + " in " + course.getTitle();
            draftQuestions.add(new PracticeQuestionItem(
                    "In the context of " + course.getTitle() + ", which statement best reflects " + topic + "?",
                    List.of(snippet, "Bypassing validation checks completely", "Ignoring prerequisite dependencies", "Deprecated manual process only"),
                    snippet,
                    "Derived directly from uploaded source: " + fileName,
                    "Refer back to section '" + topic + "' in " + fileName
            ));
        }

        auditLogService.log(actor, "AI_CONTENT_DRAFT", "Course", String.valueOf(courseId),
                "Source: " + fileName + ", extractedWords=" + wordCount + ", savedTopics=" + savedCount);

        return new TeacherGeneratedDraftDto(courseId, course.getTitle(), fileName, wordCount, outlines, suggestedTopics, draftQuestions, savedCount);
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private List<CourseEntity> resolveAccessibleCourses(AuthenticatedUserPrincipal actor, Long courseId) {
        List<CourseEntity> all = courseRepository.findAllWithCategory();
        if (actor.role() == Role.ADMIN) {
            return courseId != null
                    ? all.stream().filter(c -> Objects.equals(c.getId(), courseId)).toList()
                    : all;
        }
        if (actor.role() == Role.TEACHER) {
            return all.stream()
                    .filter(c -> Objects.equals(c.getCreatorId(), actor.id()) || c.getCourseStatus() == CourseStatus.PUBLISHED)
                    .filter(c -> courseId == null || Objects.equals(c.getId(), courseId))
                    .toList();
        }
        Set<Long> enrolledIds = enrollmentRepository.findByStudentIdAndEnrollmentStatusIn(
                actor.id(), List.of(EnrollmentStatus.ENROLLED, EnrollmentStatus.COMPLETED))
                .stream().map(CourseEnrollmentEntity::getCourseId).collect(Collectors.toSet());
        return all.stream()
                .filter(c -> enrolledIds.contains(c.getId()) || (c.getCourseStatus() == CourseStatus.PUBLISHED && Boolean.TRUE.equals(c.getIsActive())))
                .filter(c -> courseId == null || Objects.equals(c.getId(), courseId))
                .toList();
    }

    private AiConversationDto toDto(AiConversationEntity conv, String courseTitle) {
        List<AiMessageDto> msgs = messageRepository.findByConversationIdOrderByCreatedAtAscIdAsc(conv.getId()).stream()
                .map(m -> new AiMessageDto(
                        m.getId(),
                        m.getSender(),
                        m.getContent(),
                        readJsonList(m.getCitationsJson(), new TypeReference<>() {}),
                        readJsonList(m.getPracticeQuestionsJson(), new TypeReference<>() {}),
                        m.getCreatedAt()
                ))
                .toList();
        return new AiConversationDto(
                conv.getId(),
                conv.getCourseId(),
                courseTitle,
                conv.getTopicTitle(),
                conv.getMode(),
                conv.getTitle(),
                conv.getUpdatedAt(),
                msgs
        );
    }

    private Set<String> tokenize(String text) {
        if (text == null) return Set.of();
        Set<String> stop = Set.of("the", "and", "for", "with", "what", "how", "why", "this", "that", "from", "into", "about", "explain", "summary", "please", "help", "can", "you");
        return Arrays.stream(text.toLowerCase(Locale.ROOT).split("[^a-z0-9]+"))
                .filter(t -> t.length() >= 2 && !stop.contains(t))
                .collect(Collectors.toSet());
    }

    private int overlapScore(Set<String> queryTokens, String corpus) {
        if (queryTokens.isEmpty() || corpus == null || corpus.isBlank()) return 0;
        String low = corpus.toLowerCase(Locale.ROOT);
        int score = 0;
        for (String token : queryTokens) {
            if (low.contains(token)) score++;
        }
        return score;
    }

    private String safe(String s) { return s == null ? "" : s; }

    private String firstMeaningful(String... candidates) {
        for (String c : candidates) {
            if (c != null && !c.isBlank()) return c.trim();
        }
        return "Verified LMS learning unit.";
    }

    private String truncate(String s, int max) {
        if (s == null) return "";
        String clean = s.replaceAll("\\s+", " ").trim();
        return clean.length() <= max ? clean : clean.substring(0, max - 3) + "...";
    }

    private String writeJsonSafe(Object obj) {
        try {
            return objectMapper.writeValueAsString(obj);
        } catch (Exception e) {
            return "[]";
        }
    }

    private <T> List<T> readJsonList(String json, TypeReference<List<T>> ref) {
        if (json == null || json.isBlank()) return List.of();
        try {
            return objectMapper.readValue(json, ref);
        } catch (Exception e) {
            return List.of();
        }
    }
}
