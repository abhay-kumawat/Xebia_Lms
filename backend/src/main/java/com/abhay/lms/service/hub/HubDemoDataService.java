package com.abhay.lms.service.hub;

import com.abhay.lms.entity.auth.AccountStatus;
import com.abhay.lms.entity.auth.PortalType;
import com.abhay.lms.entity.auth.Role;
import com.abhay.lms.entity.auth.UserEntity;
import com.abhay.lms.entity.hub.*;
import com.abhay.lms.entity.learning.*;
import com.abhay.lms.repository.*;
import com.abhay.lms.repository.hub.*;
import com.abhay.lms.security.AuthenticatedUserPrincipal;
import com.abhay.lms.service.AuditLogService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

@Service
public class HubDemoDataService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final CategoryRepository categoryRepository;
    private final CourseRepository courseRepository;
    private final ModuleRepository moduleRepository;
    private final CourseLessonRepository lessonRepository;
    private final LessonResourceRepository resourceRepository;
    private final QuizRepository quizRepository;
    private final QuizQuestionRepository questionRepository;
    private final QuizQuestionOptionRepository optionRepository;
    private final CourseAssessmentLinkRepository assessmentLinkRepository;
    private final CourseEnrollmentRepository enrollmentRepository;
    private final CourseProgressRepository courseProgressRepository;
    private final LessonProgressRepository lessonProgressRepository;
    private final QuizAttemptRepository attemptRepository;
    private final QuizResultRepository resultRepository;
    private final EvaluationRecordRepository evaluationRepository;
    private final IssuedCertificateRepository certificateRepository;
    private final ChallengeRepository challengeRepository;
    private final ChallengeRegistrationRepository registrationRepository;
    private final ChallengeSubmissionRepository challengeSubmissionRepository;
    private final KnowledgeTopicRepository topicRepository;
    private final KnowledgeTopicEdgeRepository edgeRepository;
    private final LearningEventRepository eventRepository;
    private final LearningProfileRepository learningProfileRepository;
    private final SkillSnapshotRepository skillSnapshotRepository;
    private final AiConversationRepository aiConversationRepository;
    private final AiMessageRepository aiMessageRepository;
    private final CareerProfileRepository careerProfileRepository;
    private final ResumeExtractedSkillRepository resumeSkillRepository;
    private final HubGovernanceService governanceService;
    private final KnowledgeGraphAndSkillService knowledgeAndSkillService;
    private final AuditLogService auditLogService;

    public HubDemoDataService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            CategoryRepository categoryRepository,
            CourseRepository courseRepository,
            ModuleRepository moduleRepository,
            CourseLessonRepository lessonRepository,
            LessonResourceRepository resourceRepository,
            QuizRepository quizRepository,
            QuizQuestionRepository questionRepository,
            QuizQuestionOptionRepository optionRepository,
            CourseAssessmentLinkRepository assessmentLinkRepository,
            CourseEnrollmentRepository enrollmentRepository,
            CourseProgressRepository courseProgressRepository,
            LessonProgressRepository lessonProgressRepository,
            QuizAttemptRepository attemptRepository,
            QuizResultRepository resultRepository,
            EvaluationRecordRepository evaluationRepository,
            IssuedCertificateRepository certificateRepository,
            ChallengeRepository challengeRepository,
            ChallengeRegistrationRepository registrationRepository,
            ChallengeSubmissionRepository challengeSubmissionRepository,
            KnowledgeTopicRepository topicRepository,
            KnowledgeTopicEdgeRepository edgeRepository,
            LearningEventRepository eventRepository,
            LearningProfileRepository learningProfileRepository,
            SkillSnapshotRepository skillSnapshotRepository,
            AiConversationRepository aiConversationRepository,
            AiMessageRepository aiMessageRepository,
            CareerProfileRepository careerProfileRepository,
            ResumeExtractedSkillRepository resumeSkillRepository,
            HubGovernanceService governanceService,
            KnowledgeGraphAndSkillService knowledgeAndSkillService,
            AuditLogService auditLogService
    ) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.categoryRepository = categoryRepository;
        this.courseRepository = courseRepository;
        this.moduleRepository = moduleRepository;
        this.lessonRepository = lessonRepository;
        this.resourceRepository = resourceRepository;
        this.quizRepository = quizRepository;
        this.questionRepository = questionRepository;
        this.optionRepository = optionRepository;
        this.assessmentLinkRepository = assessmentLinkRepository;
        this.enrollmentRepository = enrollmentRepository;
        this.courseProgressRepository = courseProgressRepository;
        this.lessonProgressRepository = lessonProgressRepository;
        this.attemptRepository = attemptRepository;
        this.resultRepository = resultRepository;
        this.evaluationRepository = evaluationRepository;
        this.certificateRepository = certificateRepository;
        this.challengeRepository = challengeRepository;
        this.registrationRepository = registrationRepository;
        this.challengeSubmissionRepository = challengeSubmissionRepository;
        this.topicRepository = topicRepository;
        this.edgeRepository = edgeRepository;
        this.eventRepository = eventRepository;
        this.learningProfileRepository = learningProfileRepository;
        this.skillSnapshotRepository = skillSnapshotRepository;
        this.aiConversationRepository = aiConversationRepository;
        this.aiMessageRepository = aiMessageRepository;
        this.careerProfileRepository = careerProfileRepository;
        this.resumeSkillRepository = resumeSkillRepository;
        this.governanceService = governanceService;
        this.knowledgeAndSkillService = knowledgeAndSkillService;
        this.auditLogService = auditLogService;
    }

    @Transactional
    public Map<String, Object> seedDemoEcosystem(Long targetUserId, AuthenticatedUserPrincipal actor) {
        governanceService.getOrCreateAiConfig();
        List<CareerRoleTemplateEntity> roles = governanceService.ensureDefaultCareerRoles();

        UserEntity teacher = ensureUser("teacher@xebia.com", "Priya Sharma", Role.TEACHER, PortalType.TEACHER, "teacher123");
        UserEntity primaryStudent = ensureUser("abhay.kumawat@xebia.com", "Abhay Kumawat", Role.STUDENT, PortalType.STUDENT, "student123");
        UserEntity riya = ensureUser("riya.verma@xebia.com", "Riya Verma", Role.STUDENT, PortalType.STUDENT, "student123");
        UserEntity kabir = ensureUser("kabir.mehta@xebia.com", "Kabir Mehta", Role.STUDENT, PortalType.STUDENT, "student123");
        UserEntity ananya = ensureUser("ananya.patel@xebia.com", "Ananya Patel", Role.STUDENT, PortalType.STUDENT, "student123");

        // Subjects / Categories
        CategoryEntity springCat = ensureCategory("Enterprise Java & Spring", "#86198F", "Spring Boot microservices, JPA, and REST architecture");
        CategoryEntity aiCat = ensureCategory("Applied AI & LLMs", "#FF6B00", "Generative AI, Retrieval-Augmented Generation, and LLM evaluation");
        CategoryEntity cloudCat = ensureCategory("Cloud & DevOps", "#0EA5E9", "Kubernetes orchestration, Docker containers, and CI/CD delivery");
        CategoryEntity secCat = ensureCategory("Security Engineering", "#EF4444", "Zero-Trust Architecture, OAuth2 PKCE, and JWT hardening");
        CategoryEntity reactCat = ensureCategory("Frontend & React Engineering", "#10B981", "React 19 UI systems, state management, and performance patterns");
        CategoryEntity dataCat = ensureCategory("Data Engineering & SQL", "#6366F1", "PostgreSQL indexing, Apache Spark ETL pipelines, and analytics");

        // 6 Published Courses with modules, YouTube video lessons, text labs, and quizzes/assignments
        CourseBundle springBundle = ensureCourseBundle(
                "demo-enterprise-spring-boot",
                "Enterprise Spring Boot & Microservices",
                "Design scalable REST APIs, Spring Data JPA repositories, and PostgreSQL transactions.",
                "Spring Boot",
                springCat,
                teacher,
                "Intermediate",
                "8h 30m",
                "https://www.youtube.com/watch?v=9SGDpanrc8U",
                "https://images.unsplash.com/photo-1555066931-4365d14bab8c?w=900&auto=format&fit=crop&q=80",
                List.of("Spring Boot Auto-Configuration & Dependency Injection", "Spring Data JPA & Query Optimization", "Idempotent REST API Design"),
                "Spring Boot Production Architecture Check",
                CourseAssessmentRole.QUIZ
        );

        CourseBundle aiBundle = ensureCourseBundle(
                "demo-generative-ai-rag",
                "Generative AI & Grounded RAG Systems",
                "Build citation-grounded enterprise AI assistants without hallucinations using curated LMS materials.",
                "Generative AI",
                aiCat,
                teacher,
                "Advanced",
                "10h 15m",
                "https://www.youtube.com/watch?v=T-D1OfcDW1M",
                "https://images.unsplash.com/photo-1677442136019-21780ecad995?w=900&auto=format&fit=crop&q=80",
                List.of("Document Chunking & Semantic Grounding", "Prompt Guardrails & Citation Verification", "RAG Evaluation & Socratic Tutoring"),
                "RAG Grounding & Guardrails Assignment",
                CourseAssessmentRole.ASSIGNMENT
        );

        CourseBundle cloudBundle = ensureCourseBundle(
                "demo-cloud-kubernetes-devops",
                "Cloud-Native Kubernetes & Docker",
                "Deploy zero-downtime containerized workloads with health probes, autoscaling, and CI/CD.",
                "Kubernetes",
                cloudCat,
                teacher,
                "Intermediate",
                "7h 45m",
                "https://www.youtube.com/watch?v=X48VuDVv0do",
                "https://images.unsplash.com/photo-1667372393119-3d4c48d07fc9?w=900&auto=format&fit=crop&q=80",
                List.of("Multi-Stage Docker Containers", "Kubernetes Deployments, Services & Probes", "Canary & Blue-Green CI/CD Rollouts"),
                "Kubernetes Production Operations Quiz",
                CourseAssessmentRole.QUIZ
        );

        CourseBundle secBundle = ensureCourseBundle(
                "demo-zero-trust-security-oauth2",
                "Zero-Trust Cloud Security & OAuth2",
                "Secure microservices with OAuth2 Authorization Code + PKCE, JWT signing, and RBAC.",
                "Zero Trust",
                secCat,
                teacher,
                "Advanced",
                "6h 20m",
                "https://www.youtube.com/watch?v=996OiexHze0",
                "https://images.unsplash.com/photo-1550751827-4bd374c3f58b?w=900&auto=format&fit=crop&q=80",
                List.of("OAuth2 PKCE & Google Identity Verification", "JWT Key Rotation & RBAC Enforcement", "Zero-Trust API Gateway Policies"),
                "Zero-Trust Security & IAM Assessment",
                CourseAssessmentRole.QUIZ
        );

        ensureCourseBundle(
                "demo-react-enterprise-ui",
                "React 19 & Enterprise UI Architecture",
                "Build accessible, responsive LMS and SaaS interfaces with React hooks, Tailwind CSS, and Vite.",
                "React",
                reactCat,
                teacher,
                "Beginner",
                "6h 00m",
                "https://www.youtube.com/watch?v=SqcY0GlETPk",
                "https://images.unsplash.com/photo-1633356122544-f134324a6cee?w=900&auto=format&fit=crop&q=80",
                List.of("React Component Composition & Hooks", "Enterprise Design Systems with Tailwind CSS", "Client State & Protected Routing"),
                "React UI Architecture Check",
                CourseAssessmentRole.QUIZ
        );

        ensureCourseBundle(
                "demo-data-engineering-postgresql",
                "Data Engineering with PostgreSQL & Spark",
                "Optimize analytical SQL queries, schema indexes, and scalable batch/streaming pipelines.",
                "PostgreSQL",
                dataCat,
                teacher,
                "Intermediate",
                "7h 15m",
                "https://www.youtube.com/watch?v=qw--VYLpxG4",
                "https://images.unsplash.com/photo-1551288049-bebda4e38f71?w=900&auto=format&fit=crop&q=80",
                List.of("PostgreSQL B-Tree & Composite Indexing", "Window Functions & Query Execution Plans", "Distributed Pipelines with Apache Spark"),
                "SQL & Data Pipelines Assessment",
                CourseAssessmentRole.QUIZ
        );

        // 4 Real-World Challenges
        ChallengeEntity chOrderApi = ensureChallenge(
                "demo-challenge-order-api",
                "Resilient Event-Driven Order API",
                "Backend Architecture",
                ChallengeDifficulty.ADVANCED,
                "Build an idempotent Spring Boot Order Management API backed by PostgreSQL with transactional outbox events.",
                "Push source + JUnit 5 tests to GitHub and attach an architecture overview PDF/README.",
                springBundle.course().getId(),
                "Java,Spring Boot,PostgreSQL,REST API",
                100,
                LocalDateTime.now().plusDays(14),
                ChallengeStatus.OPEN,
                teacher
        );

        ChallengeEntity chRag = ensureChallenge(
                "demo-challenge-lms-rag",
                "Zero-Hallucination LMS RAG Companion",
                "Applied AI",
                ChallengeDifficulty.EXPERT,
                "Design a citation-grounded AI tutor API that answers student doubts strictly from approved course modules.",
                "Include unit tests proving unverified queries are declined gracefully.",
                aiBundle.course().getId(),
                "Python,Generative AI,RAG,Prompt Engineering",
                100,
                LocalDateTime.now().plusDays(21),
                ChallengeStatus.OPEN,
                teacher
        );

        ChallengeEntity chK8s = ensureChallenge(
                "demo-challenge-k8s-canary",
                "Kubernetes Zero-Downtime Canary Rollout",
                "Cloud & DevOps",
                ChallengeDifficulty.INTERMEDIATE,
                "Containerize a Spring Boot + React stack with readiness probes and rolling deployment manifests.",
                "Submit a GitHub repository with Dockerfile, Kubernetes YAML, and verification notes.",
                cloudBundle.course().getId(),
                "Kubernetes,Docker,AWS,CI/CD",
                100,
                LocalDateTime.now().plusDays(18),
                ChallengeStatus.OPEN,
                teacher
        );

        ChallengeEntity chSecurity = ensureChallenge(
                "demo-challenge-zero-trust-gw",
                "Zero-Trust OAuth2 + JWT API Gateway",
                "Security Engineering",
                ChallengeDifficulty.ADVANCED,
                "Implement role-scoped JWT filter validation with rate limiting and RBAC audit logging.",
                "Provide integration tests verifying 401/403 enforcement across Student, Teacher, and Admin tokens.",
                secBundle.course().getId(),
                "Cybersecurity,Zero Trust,OAuth2,JWT",
                100,
                LocalDateTime.now().plusDays(10),
                ChallengeStatus.OPEN,
                teacher
        );

        // Target students to populate: primary demo cohort + ALL existing STUDENT users with empty progress (or targetUserId)
        Set<Long> seededStudentIds = new LinkedHashSet<>();
        List<UserEntity> allStudents = new ArrayList<>();
        allStudents.add(primaryStudent);
        allStudents.add(riya);
        allStudents.add(kabir);
        allStudents.add(ananya);

        for (UserEntity u : userRepository.findAll()) {
            if (u.getRole() == Role.STUDENT || (targetUserId != null && Objects.equals(u.getId(), targetUserId))) {
                if (allStudents.stream().noneMatch(s -> Objects.equals(s.getId(), u.getId()))) {
                    allStudents.add(u);
                }
            }
        }

        // Seed cohort profiles accurately
        seedStudentPortfolio(primaryStudent, teacher, springBundle, aiBundle, cloudBundle, secBundle,
                chOrderApi, chRag, chK8s, chSecurity, roles.get(0),
                92.0, 84.0, 74.0, 44.0, true, 94, 86, false);
        seededStudentIds.add(primaryStudent.getId());

        seedStudentPortfolio(riya, teacher, springBundle, aiBundle, cloudBundle, secBundle,
                chOrderApi, chRag, chK8s, chSecurity, roles.get(0),
                89.0, 88.0, 91.0, 78.0, true, 90, 92, true);
        seededStudentIds.add(riya.getId());

        seedStudentPortfolio(kabir, teacher, springBundle, aiBundle, cloudBundle, secBundle,
                chOrderApi, chRag, chK8s, chSecurity, roles.get(1),
                64.0, 52.0, 58.0, 38.0, false, null, null, false);
        seededStudentIds.add(kabir.getId());

        seedStudentPortfolio(ananya, teacher, springBundle, aiBundle, cloudBundle, secBundle,
                chOrderApi, chRag, chK8s, chSecurity, roles.get(2),
                82.0, 95.0, 76.0, 68.0, true, 88, null, false);
        seededStudentIds.add(ananya.getId());

        // Also seed any additional real student (e.g. Google OAuth logged-in user) who currently has 0 enrollments
        for (UserEntity extra : allStudents) {
            if (seededStudentIds.contains(extra.getId())) continue;
            boolean isNewOrEmpty = enrollmentRepository.findByStudentIdOrderByUpdatedAtDesc(extra.getId()).isEmpty();
            if (isNewOrEmpty || (targetUserId != null && Objects.equals(extra.getId(), targetUserId))) {
                seedStudentPortfolio(extra, teacher, springBundle, aiBundle, cloudBundle, secBundle,
                        chOrderApi, chRag, chK8s, chSecurity, roles.get(0),
                        91.0, 85.0, 74.0, 46.0, true, 93, 87, false);
                seededStudentIds.add(extra.getId());
            }
        }

        if (actor != null) {
            auditLogService.log(actor, "SEED_HUB_DEMO_DATA", "LearningIntelligenceHub", "cohort",
                    "Populated faculty presentation demo data for " + seededStudentIds.size() + " learner(s)");
        }

        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("coursesSeeded", 6);
        summary.put("challengesSeeded", 4);
        summary.put("studentsSeeded", seededStudentIds.size());
        return summary;
    }

    private void seedStudentPortfolio(
            UserEntity student,
            UserEntity teacher,
            CourseBundle springBundle,
            CourseBundle aiBundle,
            CourseBundle cloudBundle,
            CourseBundle secBundle,
            ChallengeEntity chOrderApi,
            ChallengeEntity chRag,
            ChallengeEntity chK8s,
            ChallengeEntity chSecurity,
            CareerRoleTemplateEntity role,
            double springQuizPct,
            double aiAssignPct,
            double cloudQuizPct,
            double secQuizPct,
            boolean issueSpringCert,
            Integer orderChallengeScore,
            Integer k8sChallengeScore,
            boolean submitPendingSecurityChallenge
    ) {
        Long sid = student.getId();

        // 1. Enroll & record Lesson + Course Progress across all 4 courses
        enrollAndTrackCourse(student, springBundle, 3, true, LocalDateTime.now().minusDays(18));
        enrollAndTrackCourse(student, aiBundle, 2, false, LocalDateTime.now().minusDays(10));
        enrollAndTrackCourse(student, cloudBundle, 2, false, LocalDateTime.now().minusDays(6));
        enrollAndTrackCourse(student, secBundle, 1, false, LocalDateTime.now().minusDays(3));

        // 2. Record Published Quizzes / Assignments & Teacher Evaluations
        recordPublishedQuizResult(student, teacher, springBundle.quiz(), springQuizPct, "Strong mastery of Spring Boot auto-config and JPA query tuning.", LocalDateTime.now().minusDays(14));
        recordPublishedQuizResult(student, teacher, aiBundle.quiz(), aiAssignPct, "Well-grounded RAG citation workflow with clear guardrail checks.", LocalDateTime.now().minusDays(8));
        recordPublishedQuizResult(student, teacher, cloudBundle.quiz(), cloudQuizPct, "Good understanding of container probes; review canary rollout thresholds.", LocalDateTime.now().minusDays(4));
        recordPublishedQuizResult(student, teacher, secBundle.quiz(), secQuizPct, "Needs revision on OAuth2 PKCE flow and JWT key rotation before retaking.", LocalDateTime.now().minusDays(1));

        // 3. Issue Verified Course Completion Certificate for Spring Boot (if earned)
        if (issueSpringCert) {
            String certCode = "XEBIA-HUB-" + sid + "-SPRING";
            boolean alreadyIssued = certificateRepository.findByStudentIdOrderByIssuedAtDesc(sid).stream()
                    .anyMatch(c -> certCode.equals(c.getCertificateId()));
            if (!alreadyIssued) {
                certificateRepository.save(IssuedCertificateEntity.builder()
                        .certificateId(certCode)
                        .courseId(springBundle.course().getId())
                        .certificateType("COURSE")
                        .studentId(sid)
                        .studentFullName(student.getFullName())
                        .courseName(springBundle.course().getTitle())
                        .assessmentName(springBundle.course().getTitle() + " Certification")
                        .teacherName(teacher.getFullName())
                        .teacherSignatureText(teacher.getFullName())
                        .finalScoreDisplay(Math.round(springQuizPct) + "%")
                        .finalPercentage(springQuizPct)
                        .completionDate(LocalDateTime.now().minusDays(13))
                        .status(CertificateStatus.VALID)
                        .verificationHash(UUID.randomUUID().toString().replace("-", "") + sid)
                        .build());
            }
        }

        // 4. Challenge Arena Registrations & Submissions
        if (orderChallengeScore != null) {
            seedChallengeSubmission(chOrderApi, student, teacher,
                    "https://github.com/xebia-academy/" + student.getFullName().toLowerCase(Locale.ROOT).replace(" ", "-") + "-order-api",
                    "order-service-architecture.pdf",
                    "Implemented Spring Boot 3 REST API with idempotency keys, PostgreSQL migrations, and integration tests.",
                    ChallengeSubmissionStatus.GRADED, orderChallengeScore,
                    "Clean layered service architecture, strong test coverage, and zero N+1 JPA queries.",
                    LocalDateTime.now().minusDays(5));
        }
        if (k8sChallengeScore != null) {
            seedChallengeSubmission(chK8s, student, teacher,
                    "https://github.com/xebia-academy/" + student.getFullName().toLowerCase(Locale.ROOT).replace(" ", "-") + "-k8s-canary",
                    "canary-rollout-guide.md",
                    "Multi-stage Dockerfile + Kubernetes Deployment manifests with readiness/liveness probes.",
                    ChallengeSubmissionStatus.GRADED, k8sChallengeScore,
                    "Solid container hardening and clean rollout health probe config.",
                    LocalDateTime.now().minusDays(2));
        }
        if (submitPendingSecurityChallenge) {
            seedChallengeSubmission(chSecurity, student, teacher,
                    "https://github.com/xebia-academy/" + student.getFullName().toLowerCase(Locale.ROOT).replace(" ", "-") + "-oauth2-gw",
                    "oauth2-threat-model.pdf",
                    "Implemented Spring Security JWT validation filter with RBAC role tests.",
                    ChallengeSubmissionStatus.SUBMITTED, null, null, LocalDateTime.now().minusHours(8));
        }

        // 5. Learning Profile + Chronological Events + Skill Timeline Snapshots (if empty)
        LearningProfileEntity lp = learningProfileRepository.findByStudentId(sid)
                .orElseGet(() -> learningProfileRepository.save(LearningProfileEntity.builder()
                        .studentId(sid)
                        .currentStreakDays(6)
                        .longestStreakDays(9)
                        .lastActiveDate(LocalDate.now())
                        .weeklyGoalMinutes(180)
                        .totalStudyMinutes(420L)
                        .preferredAiMode(AiAssistantMode.DOUBT)
                        .learningFocus("Full-Stack Enterprise & Applied AI")
                        .build()));
        lp.setCurrentStreakDays(6);
        lp.setLongestStreakDays(Math.max(9, lp.getLongestStreakDays()));
        lp.setLastActiveDate(LocalDate.now());
        learningProfileRepository.save(lp);

        boolean hasSpringTimeline = eventRepository.findByStudentIdOrderByOccurredAtDesc(sid).stream()
                .anyMatch(e -> "Started Learning Track: Enterprise Spring Boot".equals(e.getTitle()));
        if (!hasSpringTimeline) {
            eventRepository.saveAll(List.of(
                    LearningEventEntity.builder()
                            .studentId(sid).eventType(LearningEventType.COURSE_ENROLLMENT)
                            .title("Started Learning Track: Enterprise Spring Boot")
                            .description("Enrolled in Enterprise Java & Spring track")
                            .courseId(springBundle.course().getId()).minutesSpent(15)
                            .occurredAt(LocalDateTime.now().minusDays(18)).build(),
                    LearningEventEntity.builder()
                            .studentId(sid).eventType(LearningEventType.SKILL_IMPROVEMENT)
                            .title("Spring Boot Mastery Upgraded to 92%")
                            .description("Passed Spring Boot Quiz & Completed all modules")
                            .courseId(springBundle.course().getId()).scoreOrProgress(springQuizPct).minutesSpent(45)
                            .occurredAt(LocalDateTime.now().minusDays(13)).build(),
                    LearningEventEntity.builder()
                            .studentId(sid).eventType(LearningEventType.AI_STUDY_SESSION)
                            .title("AI Study Session: Grounded RAG Citations")
                            .description("Explored document chunking & citation rules in Socratic mode")
                            .courseId(aiBundle.course().getId()).minutesSpent(25)
                            .occurredAt(LocalDateTime.now().minusDays(7)).build(),
                    LearningEventEntity.builder()
                            .studentId(sid).eventType(LearningEventType.CHALLENGE_SUBMISSION)
                            .title("Submitted Challenge: " + chOrderApi.getTitle())
                            .description("GitHub microservice solution uploaded for instructor evaluation")
                            .courseId(springBundle.course().getId()).minutesSpent(90)
                            .occurredAt(LocalDateTime.now().minusDays(6)).build(),
                    LearningEventEntity.builder()
                            .studentId(sid).eventType(LearningEventType.RESUME_ANALYSIS)
                            .title("Career Profile Skill Extraction Completed")
                            .description("Mapped LMS skills against Full-Stack Enterprise Engineer role")
                            .minutesSpent(10)
                            .occurredAt(LocalDateTime.now().minusDays(2)).build()
            ));
        }

        if (skillSnapshotRepository.findByStudentIdOrderByRecordedAtAsc(sid).isEmpty()) {
            skillSnapshotRepository.saveAll(List.of(
                    SkillSnapshotEntity.builder().studentId(sid).skillName("Spring Boot").scorePercent(68.0).sourceType("COURSE").sourceTitle("Module 1 Baseline").build(),
                    SkillSnapshotEntity.builder().studentId(sid).skillName("Spring Boot").scorePercent(springQuizPct).sourceType("QUIZ").sourceTitle(springBundle.quiz().getTitle()).build(),
                    SkillSnapshotEntity.builder().studentId(sid).skillName("Generative AI").scorePercent(aiAssignPct).sourceType("ASSIGNMENT").sourceTitle(aiBundle.quiz().getTitle()).build(),
                    SkillSnapshotEntity.builder().studentId(sid).skillName("Kubernetes").scorePercent(cloudQuizPct).sourceType("QUIZ").sourceTitle(cloudBundle.quiz().getTitle()).build(),
                    SkillSnapshotEntity.builder().studentId(sid).skillName("Zero Trust").scorePercent(secQuizPct).sourceType("QUIZ").sourceTitle(secBundle.quiz().getTitle()).build()
            ));
        }

        // 6. Grounded AI Conversation starter
        if (aiConversationRepository.findByUserIdOrderByUpdatedAtDesc(sid).isEmpty()) {
            AiConversationEntity conv = aiConversationRepository.save(AiConversationEntity.builder()
                    .userId(sid)
                    .courseId(aiBundle.course().getId())
                    .topicTitle("Grounded RAG & Guardrails")
                    .mode(AiAssistantMode.DOUBT)
                    .title("How does RAG grounding avoid hallucinations?")
                    .build());
            aiMessageRepository.save(AiMessageEntity.builder()
                    .conversation(conv)
                    .sender("USER")
                    .content("How does Retrieval-Augmented Generation avoid hallucinations in an enterprise LMS?")
                    .build());
            aiMessageRepository.save(AiMessageEntity.builder()
                    .conversation(conv)
                    .sender("ASSISTANT")
                    .content("Based on approved LMS material in **Generative AI & Grounded RAG Systems**:\n\n"
                            + "1. **Strict Retrieval Scope:** Queries retrieve snippets strictly from verified course lessons, module notes, and Knowledge Graph concepts.\n"
                            + "2. **Citation Attachment:** Every assistant claim links back to a concrete LMS lesson or resource.\n"
                            + "3. **Refusal Fallback:** When no matching approved material exists, the assistant declines rather than guessing.")
                    .citationsJson("[{\"sourceType\":\"COURSE\",\"title\":\"Generative AI & Grounded RAG Systems\",\"courseTitle\":\"Generative AI & Grounded RAG Systems\",\"route\":\"/student/courses/" + aiBundle.course().getId() + "\"}]")
                    .practiceQuestionsJson("[]")
                    .build());
        }

        // 7. Career Readiness Profile + Sample Resume Skills
        CareerProfileEntity cp = careerProfileRepository.findByStudentId(sid).orElseGet(() ->
                careerProfileRepository.save(CareerProfileEntity.builder()
                        .studentId(sid)
                        .targetRoleKey(role.getRoleKey())
                        .targetRoleTitle(role.getTitle())
                        .resumeFileName(student.getFullName().replace(" ", "_") + "_Resume.pdf")
                        .resumeUrl("/uploads/resumes/demo-resume.pdf")
                        .resumeUploadedAt(LocalDateTime.now().minusDays(2))
                        .extractedTextSnippet("Enterprise Java, Spring Boot, React, PostgreSQL, REST API, Docker, Git, Kubernetes.")
                        .build()));
        if (resumeSkillRepository.findByStudentIdOrderByExtractedAtDesc(sid).isEmpty()) {
            for (String sk : List.of("Java", "Spring Boot", "React", "PostgreSQL", "REST API", "Docker", "Git")) {
                resumeSkillRepository.save(ResumeExtractedSkillEntity.builder()
                        .careerProfile(cp)
                        .studentId(sid)
                        .skillName(sk)
                        .matchedSource("RESUME_TEXT")
                        .confidenceLabel("VERIFIED_IN_RESUME")
                        .build());
            }
        }

        // Sync Knowledge Graph & Skill Intelligence immediately for this student
        knowledgeAndSkillService.getStudentKnowledgeGraph(sid, null);
        knowledgeAndSkillService.computeAndGetSkillIntelligence(student);
    }

    private void enrollAndTrackCourse(UserEntity student, CourseBundle bundle, int completedLessonsCount, boolean markCompleted, LocalDateTime enrolledAt) {
        Long cid = bundle.course().getId();
        Long sid = student.getId();
        CourseEnrollmentEntity enrollment = enrollmentRepository.findByCourseIdAndStudentId(cid, sid).orElseGet(() ->
                enrollmentRepository.save(CourseEnrollmentEntity.builder()
                        .courseId(cid)
                        .studentId(sid)
                        .studentEmail(student.getEmail())
                        .studentName(student.getFullName())
                        .enrollmentStatus(markCompleted ? EnrollmentStatus.COMPLETED : EnrollmentStatus.ENROLLED)
                        .enrollmentSource("SELF")
                        .approvedAt(enrolledAt)
                        .completedAt(markCompleted ? enrolledAt.plusDays(5) : null)
                        .build()));
        if (markCompleted && enrollment.getEnrollmentStatus() != EnrollmentStatus.COMPLETED) {
            enrollment.setEnrollmentStatus(EnrollmentStatus.COMPLETED);
            enrollmentRepository.save(enrollment);
        }

        List<CourseLessonEntity> lessons = bundle.lessons();
        int done = Math.min(completedLessonsCount, lessons.size());
        for (int i = 0; i < done; i++) {
            CourseLessonEntity l = lessons.get(i);
            if (lessonProgressRepository.findByCourseIdAndStudentIdAndLessonId(cid, sid, l.getId()).isEmpty()) {
                lessonProgressRepository.save(LessonProgressEntity.builder()
                        .courseId(cid)
                        .moduleId(l.getModule().getId())
                        .lessonId(l.getId())
                        .studentId(sid)
                        .completed(true)
                        .timeSpentSeconds(900L + (i * 300L))
                        .lastAccessedAt(enrolledAt.plusDays(i + 1))
                        .completedAt(enrolledAt.plusDays(i + 1))
                        .build());
            }
        }

        double pct = lessons.isEmpty() ? 0.0 : Math.round((done * 1000.0) / lessons.size()) / 10.0;
        CourseProgressEntity cp = courseProgressRepository.findByCourseIdAndStudentId(cid, sid).orElseGet(() ->
                CourseProgressEntity.builder().courseId(cid).studentId(sid).build());
        cp.setCompletedLessonsCount(done);
        cp.setTotalLessonsCount(lessons.size());
        cp.setCompletedModulesCount(done >= lessons.size() ? 1 : 0);
        cp.setTotalModulesCount(1);
        cp.setPassedQuizzesCount(markCompleted ? 1 : 0);
        cp.setTotalRequiredQuizzesCount(1);
        cp.setProgressPercent(pct);
        cp.setCompleted(markCompleted);
        cp.setLastAccessedAt(LocalDateTime.now().minusDays(1));
        if (markCompleted) cp.setCompletedAt(enrolledAt.plusDays(5));
        courseProgressRepository.save(cp);
    }

    private void recordPublishedQuizResult(UserEntity student, UserEntity teacher, QuizEntity quiz, double pct, String feedback, LocalDateTime ts) {
        if (attemptRepository.findByQuizIdAndStudentIdOrderByAttemptNumberDesc(quiz.getId(), student.getId()).isEmpty()) {
            double total = quiz.getTotalMarks() != null && quiz.getTotalMarks() > 0 ? quiz.getTotalMarks() : 30.0;
            double obtained = Math.round((pct / 100.0) * total * 10.0) / 10.0;
            boolean passed = pct >= (quiz.getPassingPercent() != null ? quiz.getPassingPercent() : 60);

            QuizAttemptEntity attempt = attemptRepository.save(QuizAttemptEntity.builder()
                    .quizId(quiz.getId())
                    .studentId(student.getId())
                    .attemptNumber(1)
                    .status(AttemptStatus.PUBLISHED)
                    .expiresAt(ts.plusMinutes(25))
                    .submittedAt(ts)
                    .autoGradedMarks(obtained)
                    .manualMarks(0.0)
                    .obtainedMarks(obtained)
                    .totalMarks(total)
                    .percentage(pct)
                    .correctCount(passed ? 2 : 1)
                    .incorrectCount(passed ? 1 : 2)
                    .unansweredCount(0)
                    .build());

            resultRepository.save(QuizResultEntity.builder()
                    .attemptId(attempt.getId())
                    .quizId(quiz.getId())
                    .studentId(student.getId())
                    .obtainedMarks(obtained)
                    .totalMarks(total)
                    .percentage(pct)
                    .passingMarks(total * 0.6)
                    .passed(passed)
                    .resultStatus(ResultStatus.PUBLISHED)
                    .publishedAt(ts)
                    .publishedById(teacher.getId())
                    .build());

            evaluationRepository.save(EvaluationRecordEntity.builder()
                    .attemptId(attempt.getId())
                    .evaluatorId(teacher.getId())
                    .evaluatorName(teacher.getFullName())
                    .evaluationStatus(EvaluationStatus.PUBLISHED)
                    .autoMarks(obtained)
                    .manualMarks(0.0)
                    .totalObtainedMarks(obtained)
                    .overallFeedback(feedback)
                    .evaluatedAt(ts)
                    .approvedAt(ts)
                    .publishedAt(ts)
                    .build());
        }
    }

    private void seedChallengeSubmission(
            ChallengeEntity challenge,
            UserEntity student,
            UserEntity teacher,
            String repoUrl,
            String docName,
            String notes,
            ChallengeSubmissionStatus status,
            Integer score,
            String feedback,
            LocalDateTime ts
    ) {
        if (registrationRepository.findByChallengeIdAndStudentId(challenge.getId(), student.getId()).isEmpty()) {
            registrationRepository.save(ChallengeRegistrationEntity.builder()
                    .challenge(challenge)
                    .studentId(student.getId())
                    .build());
        }
        if (challengeSubmissionRepository.findFirstByChallengeIdAndStudentIdOrderBySubmittedAtDesc(challenge.getId(), student.getId()).isEmpty()) {
            challengeSubmissionRepository.save(ChallengeSubmissionEntity.builder()
                    .challenge(challenge)
                    .studentId(student.getId())
                    .githubRepoUrl(repoUrl)
                    .liveDemoUrl("https://xebia-lms-sand.vercel.app/")
                    .documentationFileName(docName)
                    .documentationUrl("/uploads/challenges/" + docName)
                    .summaryNotes(notes)
                    .status(status)
                    .score(score)
                    .teacherFeedback(feedback)
                    .evaluatedById(status == ChallengeSubmissionStatus.GRADED ? teacher.getId() : null)
                    .evaluatedAt(status == ChallengeSubmissionStatus.GRADED ? ts : null)
                    .build());
        }
    }

    private UserEntity ensureUser(String email, String fullName, Role role, PortalType portal, String rawPassword) {
        return userRepository.findByEmailIgnoreCase(email).orElseGet(() ->
                userRepository.save(UserEntity.builder()
                        .email(email)
                        .fullName(fullName)
                        .role(role)
                        .assignedPortal(portal)
                        .accountStatus(AccountStatus.ACTIVE)
                        .emailVerified(true)
                        .portalAccessRevoked(false)
                        .profilePicture("https://api.dicebear.com/7.x/initials/svg?seed=" + fullName.replace(" ", "%20"))
                        .passwordHash(passwordEncoder.encode(rawPassword))
                        .build()));
    }

    private CategoryEntity ensureCategory(String name, String color, String description) {
        return categoryRepository.findAll().stream()
                .filter(c -> name.equalsIgnoreCase(c.getName()))
                .findFirst()
                .orElseGet(() -> categoryRepository.save(CategoryEntity.builder()
                        .name(name)
                        .color(color)
                        .description(description)
                        .isActive(true)
                        .build()));
    }

    private record CourseBundle(CourseEntity course, List<CourseLessonEntity> lessons, QuizEntity quiz) {}

    private CourseBundle ensureCourseBundle(
            String slug,
            String title,
            String shortDesc,
            String primarySkill,
            CategoryEntity cat,
            UserEntity teacher,
            String level,
            String duration,
            String youtubeUrl,
            String thumbnailUrl,
            List<String> lessonTitles,
            String quizTitle,
            CourseAssessmentRole assessmentRole
    ) {
        CourseEntity course = courseRepository.findBySlug(slug).orElseGet(() ->
                courseRepository.save(CourseEntity.builder()
                        .title(title)
                        .slug(slug)
                        .shortDescription(shortDesc)
                        .description(shortDesc + " Includes YouTube architecture walkthroughs, hands-on labs, assessments, and Knowledge Graph checkpoints.")
                        .learningOutcomes("Master " + primarySkill + " architectural patterns and production verification workflows.")
                        .prerequisites("Core programming fundamentals and Git version control.")
                        .primaryKeyword(primarySkill)
                        .thumbnail(thumbnailUrl)
                        .youtubeVideoUrl(youtubeUrl)
                        .previewVideoUrl(youtubeUrl)
                        .level(level)
                        .language("English")
                        .duration(duration)
                        .category(cat)
                        .creatorId(teacher.getId())
                        .creatorEmail(teacher.getEmail())
                        .instructorName(teacher.getFullName())
                        .courseStatus(CourseStatus.PUBLISHED)
                        .isPublished(true)
                        .isActive(true)
                        .visibility(CourseVisibility.PUBLIC)
                        .enrollmentMode(EnrollmentMode.OPEN)
                        .certificateEnabled(true)
                        .completionCriteria(CompletionCriteria.ALL_LESSONS)
                        .build()));

        // Backfill YouTube URL & thumbnail on existing demo courses if absent
        boolean courseDirty = false;
        if (course.getYoutubeVideoUrl() == null || course.getYoutubeVideoUrl().isBlank()) {
            course.setYoutubeVideoUrl(youtubeUrl);
            course.setPreviewVideoUrl(youtubeUrl);
            courseDirty = true;
        }
        if (course.getThumbnail() == null || course.getThumbnail().isBlank()) {
            course.setThumbnail(thumbnailUrl);
            courseDirty = true;
        }
        if (courseDirty) {
            course = courseRepository.save(course);
        }

        List<ModuleEntity> mods = moduleRepository.findByCourseIdOrderByModuleOrderAscIdAsc(course.getId());
        ModuleEntity module = mods.isEmpty()
                ? moduleRepository.save(ModuleEntity.builder()
                        .title(primarySkill + " Core Architecture")
                        .description("Core modules, YouTube video sessions, and guided labs for " + title)
                        .moduleOrder(1)
                        .isActive(true)
                        .course(course)
                        .build())
                : mods.get(0);

        List<CourseLessonEntity> lessons = lessonRepository.findByCourseIdOrderByLessonOrderAscIdAsc(course.getId());
        if (lessons.isEmpty()) {
            lessons = new ArrayList<>();
            // Lesson 1: YouTube Video Walkthrough
            lessons.add(lessonRepository.save(CourseLessonEntity.builder()
                    .courseId(course.getId())
                    .module(module)
                    .title(lessonTitles.get(0) + " (Video Lecture)")
                    .description("Instructor-curated YouTube video walkthrough for " + title + ".")
                    .lessonType(LessonType.YOUTUBE)
                    .lessonOrder(1)
                    .durationMinutes(25)
                    .contentUrl(youtubeUrl)
                    .textContent("Watch the complete video lecture and review key architectural highlights below.")
                    .isPreview(true)
                    .isActive(true)
                    .build()));
            for (int i = 1; i < lessonTitles.size(); i++) {
                String lt = lessonTitles.get(i);
                lessons.add(lessonRepository.save(CourseLessonEntity.builder()
                        .courseId(course.getId())
                        .module(module)
                        .title(lt)
                        .description("Verified LMS lesson covering " + lt + " inside " + title + ".")
                        .lessonType(LessonType.TEXT)
                        .lessonOrder(i + 1)
                        .durationMinutes(20)
                        .textContent(lt + ": " + shortDesc + " Key production practices include schema integrity, automated verification, and least-privilege access control.")
                        .isActive(true)
                        .build()));
            }
        } else if (lessons.stream().noneMatch(l -> l.getLessonType() == LessonType.YOUTUBE)) {
            CourseLessonEntity ytLesson = lessonRepository.save(CourseLessonEntity.builder()
                    .courseId(course.getId())
                    .module(module)
                    .title(primarySkill + " Video Walkthrough")
                    .description("Instructor-curated YouTube video lecture for " + title + ".")
                    .lessonType(LessonType.YOUTUBE)
                    .lessonOrder(lessons.size() + 1)
                    .durationMinutes(25)
                    .contentUrl(youtubeUrl)
                    .textContent("Watch the embedded YouTube lecture for " + title + ".")
                    .isPreview(true)
                    .isActive(true)
                    .build());
            lessons = new ArrayList<>(lessons);
            lessons.add(ytLesson);
        }

        final CourseEntity savedCourse = course;
        QuizEntity quiz = quizRepository.findAll().stream()
                .filter(q -> Objects.equals(q.getCourseId(), savedCourse.getId()))
                .findFirst()
                .orElseGet(() -> {
                    QuizEntity q = quizRepository.save(QuizEntity.builder()
                            .title(quizTitle)
                            .course(savedCourse.getTitle())
                            .courseId(savedCourse.getId())
                            .teacherId(teacher.getId())
                            .teacherName(teacher.getFullName())
                            .description("Mastery checkpoint for " + title)
                            .durationMinutes(20)
                            .passingPercent(60)
                            .totalMarks(30)
                            .maxAttempts(3)
                            .status(QuizStatus.PUBLISHED)
                            .certificateEnabled(false)
                            .build());
                    for (int i = 0; i < 3; i++) {
                        QuizQuestionEntity qq = questionRepository.save(QuizQuestionEntity.builder()
                                .quiz(q)
                                .questionType(QuestionType.MCQ)
                                .orderIndex(i + 1)
                                .question("Which design principle directly strengthens " + lessonTitles.get(Math.min(i, lessonTitles.size() - 1)) + "?")
                                .marks(10)
                                .explanation("Grounded in " + title + " core architecture standards.")
                                .build());
                        optionRepository.save(QuizQuestionOptionEntity.builder()
                                .question(qq).optionLabel("A").optionText("Automated validation, clean boundaries, and least-privilege design")
                                .isCorrect(true).orderIndex(1).build());
                        optionRepository.save(QuizQuestionOptionEntity.builder()
                                .question(qq).optionLabel("B").optionText("Skipping verification and hardcoding credentials")
                                .isCorrect(false).orderIndex(2).build());
                    }
                    return q;
                });

        if (assessmentLinkRepository.findByCourseIdOrderByOrderIndexAscIdAsc(course.getId()).isEmpty()) {
            assessmentLinkRepository.save(CourseAssessmentLinkEntity.builder()
                    .courseId(course.getId())
                    .moduleId(module.getId())
                    .quizId(quiz.getId())
                    .assessmentRole(assessmentRole)
                    .requiredForCompletion(true)
                    .passingPercent(60)
                    .maxMarks(30)
                    .orderIndex(1)
                    .build());
        }

        knowledgeAndSkillService.syncCourseTopicsIfMissing(course);
        return new CourseBundle(course, lessons, quiz);
    }

    private ChallengeEntity ensureChallenge(
            String slug,
            String title,
            String category,
            ChallengeDifficulty difficulty,
            String description,
            String instructions,
            Long courseId,
            String skillTags,
            int maxScore,
            LocalDateTime deadline,
            ChallengeStatus status,
            UserEntity teacher
    ) {
        return challengeRepository.findBySlug(slug).orElseGet(() ->
                challengeRepository.save(ChallengeEntity.builder()
                        .title(title)
                        .slug(slug)
                        .category(category)
                        .difficulty(difficulty)
                        .description(description)
                        .instructions(instructions)
                        .courseId(courseId)
                        .skillTags(skillTags)
                        .maxScore(maxScore)
                        .deadline(deadline)
                        .status(status)
                        .createdById(teacher.getId())
                        .createdByName(teacher.getFullName())
                        .build()));
    }
}
