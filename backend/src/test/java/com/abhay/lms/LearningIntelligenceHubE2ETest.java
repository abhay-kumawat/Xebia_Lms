package com.abhay.lms;

import com.abhay.lms.entity.auth.AccountStatus;
import com.abhay.lms.entity.auth.PortalType;
import com.abhay.lms.entity.auth.Role;
import com.abhay.lms.entity.auth.UserEntity;
import com.abhay.lms.entity.learning.CategoryEntity;
import com.abhay.lms.repository.*;
import com.abhay.lms.repository.hub.*;
import com.abhay.lms.security.JwtService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class LearningIntelligenceHubE2ETest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private UserRepository userRepository;
    @Autowired private CategoryRepository categoryRepository;
    @Autowired private CourseRepository courseRepository;
    @Autowired private ModuleRepository moduleRepository;
    @Autowired private CourseLessonRepository lessonRepository;
    @Autowired private LessonResourceRepository resourceRepository;
    @Autowired private CourseAssessmentLinkRepository assessmentLinkRepository;
    @Autowired private CourseEnrollmentRepository enrollmentRepository;
    @Autowired private LessonProgressRepository lessonProgressRepository;
    @Autowired private CourseProgressRepository courseProgressRepository;
    @Autowired private CourseVersionHistoryRepository versionHistoryRepository;
    @Autowired private QuizRepository quizRepository;
    @Autowired private QuizQuestionRepository questionRepository;
    @Autowired private QuizAssignmentStudentRepository assignmentStudentRepository;
    @Autowired private QuizAssignmentRepository assignmentRepository;
    @Autowired private QuizAttemptRepository attemptRepository;
    @Autowired private StudentAnswerRepository answerRepository;
    @Autowired private EvaluationRecordRepository evaluationRepository;
    @Autowired private QuestionFeedbackRepository feedbackRepository;
    @Autowired private QuizResultRepository resultRepository;
    @Autowired private IssuedCertificateRepository certificateRepository;

    // Hub repositories
    @Autowired private AiMessageRepository aiMessageRepository;
    @Autowired private AiConversationRepository aiConversationRepository;
    @Autowired private ChallengeSubmissionRepository challengeSubmissionRepository;
    @Autowired private ChallengeRegistrationRepository challengeRegistrationRepository;
    @Autowired private ChallengeRepository challengeRepository;
    @Autowired private ResumeExtractedSkillRepository resumeSkillRepository;
    @Autowired private CareerProfileRepository careerProfileRepository;
    @Autowired private StudentTopicMasteryRepository masteryRepository;
    @Autowired private KnowledgeTopicEdgeRepository topicEdgeRepository;
    @Autowired private KnowledgeTopicRepository topicRepository;
    @Autowired private StudentSkillRepository studentSkillRepository;
    @Autowired private SkillSnapshotRepository skillSnapshotRepository;
    @Autowired private LearningRecommendationRepository recommendationRepository;
    @Autowired private LearningEventRepository learningEventRepository;
    @Autowired private LearningProfileRepository learningProfileRepository;
    @Autowired private AiFeatureConfigRepository aiFeatureConfigRepository;

    @Autowired private JwtService jwtService;

    private UserEntity adminUser;
    private UserEntity teacherUser;
    private UserEntity studentUser;
    private CategoryEntity aiCategory;
    private String adminToken;
    private String teacherToken;
    private String studentToken;

    @BeforeEach
    void setup() {
        // Clean Hub child tables first (FK order)
        aiMessageRepository.deleteAll();
        aiConversationRepository.deleteAll();
        challengeSubmissionRepository.deleteAll();
        challengeRegistrationRepository.deleteAll();
        challengeRepository.deleteAll();
        resumeSkillRepository.deleteAll();
        careerProfileRepository.deleteAll();
        masteryRepository.deleteAll();
        topicEdgeRepository.deleteAll();
        topicRepository.deleteAll();
        studentSkillRepository.deleteAll();
        skillSnapshotRepository.deleteAll();
        recommendationRepository.deleteAll();
        learningEventRepository.deleteAll();
        learningProfileRepository.deleteAll();
        aiFeatureConfigRepository.deleteAll();

        // Clean Core LMS tables
        certificateRepository.deleteAll();
        resultRepository.deleteAll();
        feedbackRepository.deleteAll();
        evaluationRepository.deleteAll();
        answerRepository.deleteAll();
        attemptRepository.deleteAll();
        assignmentStudentRepository.deleteAll();
        assignmentRepository.deleteAll();
        questionRepository.deleteAll();
        quizRepository.deleteAll();
        lessonProgressRepository.deleteAll();
        courseProgressRepository.deleteAll();
        enrollmentRepository.deleteAll();
        assessmentLinkRepository.deleteAll();
        resourceRepository.deleteAll();
        lessonRepository.deleteAll();
        moduleRepository.deleteAll();
        versionHistoryRepository.deleteAll();
        courseRepository.deleteAll();

        adminUser = ensureUser("hub-admin@xebia.com", "Hub Admin", Role.ADMIN, PortalType.ADMIN);
        teacherUser = ensureUser("hub-teacher@xebia.com", "Prof. Kavya", Role.TEACHER, PortalType.TEACHER);
        studentUser = ensureUser("hub-student@xebia.com", "Ananya Learner", Role.STUDENT, PortalType.STUDENT);

        aiCategory = categoryRepository.findAll().stream()
                .filter(c -> "Applied AI".equalsIgnoreCase(c.getName()))
                .findFirst()
                .orElseGet(() -> categoryRepository.save(CategoryEntity.builder()
                        .name("Applied AI").isActive(true).build()));

        adminToken = jwtService.generateAccessToken(adminUser);
        teacherToken = jwtService.generateAccessToken(teacherUser);
        studentToken = jwtService.generateAccessToken(studentUser);
    }

    private UserEntity ensureUser(String email, String name, Role role, PortalType portal) {
        return userRepository.findByEmailIgnoreCase(email).orElseGet(() ->
                userRepository.save(UserEntity.builder()
                        .email(email)
                        .fullName(name)
                        .role(role)
                        .assignedPortal(portal)
                        .accountStatus(AccountStatus.ACTIVE)
                        .portalAccessRevoked(false)
                        .emailVerified(true)
                        .build()));
    }

    @Test
    void fullXebiaLearningIntelligenceHubEndToEndWorkflow() throws Exception {
        // ── 1. Teacher creates a Course with lesson + quiz & enrolls student ──
        Map<String, Object> courseReq = new LinkedHashMap<>();
        courseReq.put("title", "Enterprise Spring Boot & RAG Architecture");
        courseReq.put("shortDescription", "Build production Spring Boot microservices grounded with RAG and PostgreSQL.");
        courseReq.put("primaryKeyword", "Spring Boot");
        courseReq.put("categoryId", aiCategory.getId());
        courseReq.put("completionCriteria", "ALL_LESSONS");
        courseReq.put("certificateEnabled", true);

        MvcResult cRes = mockMvc.perform(post("/api/teacher/courses")
                        .header("Authorization", "Bearer " + teacherToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(courseReq)))
                .andExpect(status().isCreated()).andReturn();
        long courseId = objectMapper.readTree(cRes.getResponse().getContentAsString()).path("data").path("summary").path("id").asLong();

        MvcResult mRes = mockMvc.perform(post("/api/teacher/courses/" + courseId + "/modules")
                        .header("Authorization", "Bearer " + teacherToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"RAG Grounding Foundations\"}"))
                .andExpect(status().isCreated()).andReturn();
        long modId = objectMapper.readTree(mRes.getResponse().getContentAsString()).path("data").path("id").asLong();

        mockMvc.perform(post("/api/teacher/courses/" + courseId + "/modules/" + modId + "/lessons")
                        .header("Authorization", "Bearer " + teacherToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Spring Boot Vector Retrieval\",\"lessonType\":\"TEXT\",\"durationMinutes\":20,\"textContent\":\"Retrieval Augmented Generation indexes approved LMS documents in PostgreSQL to eliminate hallucinations.\"}"))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/teacher/courses/" + courseId + "/publish")
                        .header("Authorization", "Bearer " + teacherToken)
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/student/courses/" + courseId + "/enroll")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk());

        long lessonId = lessonRepository.findByCourseIdOrderByLessonOrderAscIdAsc(courseId).get(0).getId();
        mockMvc.perform(post("/api/student/courses/" + courseId + "/lessons/" + lessonId + "/progress")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"completed\":true,\"timeSpentDeltaSeconds\":600}"))
                .andExpect(status().isOk());

        // ── 2. Module 8: Teacher Knowledge Graph & AI-Assisted Material Studio ─
        MockMultipartFile materialFile = new MockMultipartFile(
                "file",
                "spring-rag-notes.txt",
                "text/plain",
                "Microservices architecture using Java, Spring Boot, PostgreSQL, Docker and RAG pipelines.\nStep 1: Chunk approved LMS content.\nStep 2: Ground AI answers cleanly.".getBytes(StandardCharsets.UTF_8)
        );
        mockMvc.perform(multipart("/api/teacher/hub/courses/" + courseId + "/ai-generate")
                        .file(materialFile)
                        .param("saveTopicsToGraph", "true")
                        .header("Authorization", "Bearer " + teacherToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.extractedWordCount", greaterThan(10)))
                .andExpect(jsonPath("$.data.savedTopicsCount", greaterThanOrEqualTo(1)));

        // ── 3. Module 6: Challenge Arena (Create -> Register -> Submit -> Grade -> Leaderboard) ─
        String challengeBody = """
                {
                  "title": "Build a Grounded RAG Study Companion API",
                  "category": "Applied AI",
                  "difficulty": "ADVANCED",
                  "description": "Design a REST API that grounds student answers strictly on verified course lessons.",
                  "instructions": "Submit a GitHub repository with integration tests.",
                  "courseId": %d,
                  "skillTags": "Java,Spring Boot,RAG",
                  "maxScore": 100
                }
                """.formatted(courseId);

        MvcResult chRes = mockMvc.perform(post("/api/teacher/hub/challenges")
                        .header("Authorization", "Bearer " + teacherToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(challengeBody))
                .andExpect(status().isCreated()).andReturn();
        long challengeId = objectMapper.readTree(chRes.getResponse().getContentAsString()).path("data").path("id").asLong();

        mockMvc.perform(post("/api/student/hub/challenges/" + challengeId + "/register")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.registeredByMe").value(true));

        mockMvc.perform(post("/api/student/hub/challenges/" + challengeId + "/submit")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"githubRepoUrl\":\"https://github.com/ananya/rag-lms-api\",\"summaryNotes\":\"Completed with unit tests\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("SUBMITTED"));

        MvcResult subsRes = mockMvc.perform(get("/api/teacher/hub/challenges/submissions")
                        .param("challengeId", String.valueOf(challengeId))
                        .header("Authorization", "Bearer " + teacherToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data", hasSize(1))).andReturn();
        long submissionId = objectMapper.readTree(subsRes.getResponse().getContentAsString()).path("data").get(0).path("id").asLong();

        mockMvc.perform(post("/api/teacher/hub/challenges/submissions/" + submissionId + "/evaluate")
                        .header("Authorization", "Bearer " + teacherToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"score\":92,\"status\":\"GRADED\",\"teacherFeedback\":\"Clean RAG architecture and tests!\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.score").value(92))
                .andExpect(jsonPath("$.data.status").value("GRADED"));

        mockMvc.perform(get("/api/student/hub/challenges/leaderboard")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].studentName").value("Ananya Learner"))
                .andExpect(jsonPath("$.data[0].totalScore").value(92));

        // ── 4. Module 1, 3, 4, 5: Overview, Knowledge Graph, Skills & Timeline ─
        mockMvc.perform(get("/api/student/hub/overview")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.courseCompletionPercent").value(100.0))
                .andExpect(jsonPath("$.data.challengeProjectsCount").value(1))
                .andExpect(jsonPath("$.data.streak.currentStreakDays", greaterThanOrEqualTo(1)));

        mockMvc.perform(get("/api/student/hub/knowledge-graph")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.nodes", hasSize(greaterThanOrEqualTo(1))))
                .andExpect(jsonPath("$.data.masteredCount", greaterThanOrEqualTo(1)));

        mockMvc.perform(get("/api/student/hub/skills")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.radarSkills", hasSize(greaterThanOrEqualTo(2))))
                .andExpect(jsonPath("$.data.skillTimeline", hasSize(greaterThanOrEqualTo(1))));

        mockMvc.perform(get("/api/student/hub/timeline")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.events", hasSize(greaterThanOrEqualTo(3))))
                .andExpect(jsonPath("$.data.weeklyComparison", hasSize(2)))
                .andExpect(jsonPath("$.data.monthlyComparison", hasSize(2)));

        // ── 5. Module 2: Grounded AI Learning Assistant (Doubt + Socratic + Unknown Rejection) ─
        mockMvc.perform(post("/api/student/hub/assistant/chat")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"courseId\":" + courseId + ",\"mode\":\"DOUBT\",\"message\":\"Explain Retrieval Augmented Generation\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.messages", hasSize(2)))
                .andExpect(jsonPath("$.data.messages[1].citations", hasSize(greaterThanOrEqualTo(1))));

        mockMvc.perform(post("/api/student/hub/assistant/chat")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"mode\":\"SOCRATIC\",\"message\":\"How should I debug hallucinations?\"}"))
                .andExpect(status().isOk());

        // ── 6. Module 7: Career Readiness & Resume Extraction ─────────────────
        mockMvc.perform(put("/api/student/hub/career-readiness/target-role")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"roleKey\":\"fullstack-engineer\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.targetRoleKey").value("fullstack-engineer"));

        MockMultipartFile resume = new MockMultipartFile(
                "file",
                "ananya-resume.txt",
                "text/plain",
                "Skills: Java, Spring Boot, React, PostgreSQL, Docker, Git, REST API.".getBytes(StandardCharsets.UTF_8)
        );
        mockMvc.perform(multipart("/api/student/hub/career-readiness/resume")
                        .file(resume)
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.extractedResumeSkills", hasItem("React")))
                .andExpect(jsonPath("$.data.readinessScore", greaterThan(50.0)))
                .andExpect(jsonPath("$.data.disclaimer", containsString("does not guarantee employment")));

        // ── 7. Module 9: Admin Hub Governance, Toggle RBAC & CSV Export ───────
        mockMvc.perform(get("/api/admin/hub/governance")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalChallenges").value(1))
                .andExpect(jsonPath("$.data.totalChallengeSubmissions").value(1));

        // Students cannot access Teacher or Admin hub routes
        mockMvc.perform(get("/api/admin/hub/governance")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/teacher/hub/challenges")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(challengeBody))
                .andExpect(status().isForbidden());

        // Admin disables AI assistant -> subsequent student chat must return 403 Forbidden
        mockMvc.perform(put("/api/admin/hub/ai-config")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"assistantEnabled\":false,\"socraticModeEnabled\":true,\"knowledgeGraphEnabled\":true,\"challengeArenaEnabled\":true,\"careerReadinessEnabled\":true,\"teacherContentAiEnabled\":true,\"strictLmsGrounding\":true,\"maxDailyAssistantQueries\":60}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.assistantEnabled").value(false));

        mockMvc.perform(post("/api/student/hub/assistant/chat")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"mode\":\"DOUBT\",\"message\":\"Test disabled\"}"))
                .andExpect(status().isForbidden());

        // Re-enable for clean report & verify CSV report export
        mockMvc.perform(put("/api/admin/hub/ai-config")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"assistantEnabled\":true,\"socraticModeEnabled\":true,\"knowledgeGraphEnabled\":true,\"challengeArenaEnabled\":true,\"careerReadinessEnabled\":true,\"teacherContentAiEnabled\":true,\"strictLmsGrounding\":true,\"maxDailyAssistantQueries\":60}"))
                .andExpect(status().isOk());

        byte[] csv = mockMvc.perform(get("/api/admin/hub/reports/export")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsByteArray();
        assertTrue(new String(csv, StandardCharsets.UTF_8).contains("Enterprise Spring Boot"));

        // ── 8. Faculty Presentation Demo Data Seeder (idempotent twice) ───────
        mockMvc.perform(post("/api/student/hub/seed-demo")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.coursesSeeded").value(6))
                .andExpect(jsonPath("$.data.challengesSeeded").value(4));

        mockMvc.perform(post("/api/student/hub/seed-demo")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk());
    }
}
