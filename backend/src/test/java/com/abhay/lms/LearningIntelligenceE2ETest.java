package com.abhay.lms;

import com.abhay.lms.entity.auth.AccountStatus;
import com.abhay.lms.entity.auth.PortalType;
import com.abhay.lms.entity.auth.Role;
import com.abhay.lms.entity.auth.UserEntity;
import com.abhay.lms.entity.learning.*;
import com.abhay.lms.repository.*;
import com.abhay.lms.security.JwtService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.LinkedHashMap;
import java.util.Map;

import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class LearningIntelligenceE2ETest {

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
    @Autowired private JwtService jwtService;

    private UserEntity adminUser;
    private UserEntity teacherUser;
    private UserEntity otherTeacher;
    private UserEntity studentUser;
    private CategoryEntity cloudCat;
    private CategoryEntity securityCat;
    private String adminToken;
    private String teacherToken;
    private String otherTeacherToken;
    private String studentToken;

    @BeforeEach
    void setup() {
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

        adminUser = ensureUser("intel-admin@xebia.com", "Intel Admin", Role.ADMIN, PortalType.ADMIN);
        teacherUser = ensureUser("intel-teacher@xebia.com", "Dr. Meera", Role.TEACHER, PortalType.TEACHER);
        otherTeacher = ensureUser("intel-other@xebia.com", "Unrelated Instructor", Role.TEACHER, PortalType.TEACHER);
        studentUser = ensureUser("intel-student@xebia.com", "Kabir Student", Role.STUDENT, PortalType.STUDENT);

        cloudCat = categoryRepository.findAll().stream()
                .filter(c -> "Cloud & DevOps".equalsIgnoreCase(c.getName()))
                .findFirst()
                .orElseGet(() -> categoryRepository.save(CategoryEntity.builder()
                        .name("Cloud & DevOps").isActive(true).build()));
        securityCat = categoryRepository.findAll().stream()
                .filter(c -> "Security Engineering".equalsIgnoreCase(c.getName()))
                .findFirst()
                .orElseGet(() -> categoryRepository.save(CategoryEntity.builder()
                        .name("Security Engineering").isActive(true).build()));

        adminToken = jwtService.generateAccessToken(adminUser);
        teacherToken = jwtService.generateAccessToken(teacherUser);
        otherTeacherToken = jwtService.generateAccessToken(otherTeacher);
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
    void fullExplainableIntelligenceSkillPassportAndTeacherInsightsWorkflow() throws Exception {
        // 1. Create Strong Course (1 lesson, 1 MCQ quiz) and Weak Course (1 lesson, 1 MCQ quiz)
        long strongCourseId = createPublishedCourse("AWS Solutions Mastery", cloudCat.getId(), "Strong foundation lesson");
        long weakCourseId = createPublishedCourse("Zero-Trust Network Security", securityCat.getId(), "IAM & Zero-Trust Revision");

        long[] strongQuiz = createSingleMcqQuiz(strongCourseId, "AWS Quiz");
        long[] weakQuiz = createSingleMcqQuiz(weakCourseId, "Zero-Trust Security Quiz");

        attachQuiz(strongCourseId, strongQuiz[0]);
        attachQuiz(weakCourseId, weakQuiz[0]);

        // 2. Enroll student in both courses
        mockMvc.perform(post("/api/student/courses/" + strongCourseId + "/enroll")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/student/courses/" + weakCourseId + "/enroll")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk());

        // Complete strong course lesson + pass strong quiz (100%) -> triggers Course Certificate
        Long strongLessonId = lessonRepository.findByCourseIdOrderByLessonOrderAscIdAsc(strongCourseId).get(0).getId();
        mockMvc.perform(post("/api/student/courses/" + strongCourseId + "/lessons/" + strongLessonId + "/progress")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"completed\":true,\"timeSpentDeltaSeconds\":300}"))
                .andExpect(status().isOk());

        takeAndPublishQuiz(strongQuiz, true); // 100% pass

        // Fail weak quiz (0%) & leave weak course lesson incomplete
        takeAndPublishQuiz(weakQuiz, false); // 0% fail

        // 3. Student Learning Intelligence & Personalized Path verification
        mockMvc.perform(get("/api/student/intelligence/overview")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.strongTopics", hasSize(1)))
                .andExpect(jsonPath("$.data.strongTopics[0].courseTitle").value("AWS Solutions Mastery"))
                .andExpect(jsonPath("$.data.weakTopics", hasSize(1)))
                .andExpect(jsonPath("$.data.weakTopics[0].courseTitle").value("Zero-Trust Network Security"))
                .andExpect(jsonPath("$.data.supportIndicator.supportLevel").value("HIGH"))
                .andExpect(jsonPath("$.data.personalizedPath", hasSize(greaterThanOrEqualTo(2))))
                .andExpect(jsonPath("$.data.explainableRules", hasSize(4)));

        // 4. Smart Skill Passport JSON + downloadable PDF
        mockMvc.perform(get("/api/student/intelligence/skill-passport")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.verifiedCertificatesCount").value(greaterThanOrEqualTo(1)))
                .andExpect(jsonPath("$.data.skills[?(@.proficiencyLevel=='VERIFIED_MASTER')]", hasSize(1)));

        byte[] passportPdf = mockMvc.perform(get("/api/student/intelligence/skill-passport/pdf")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF))
                .andReturn().getResponse().getContentAsByteArray();
        assertTrue(passportPdf.length > 500);

        // 5. Teacher Intelligence Dashboard + Individual Report + RBAC isolation
        mockMvc.perform(get("/api/teacher/intelligence/dashboard")
                        .header("Authorization", "Bearer " + teacherToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalStudentsAnalyzed").value(1))
                .andExpect(jsonPath("$.data.studentsNeedingSupportCount").value(1))
                .andExpect(jsonPath("$.data.difficultTopics[0].topicTitle").value("Zero-Trust Security Quiz"))
                .andExpect(jsonPath("$.data.difficultTopics[0].difficultyRating").value("CRITICAL"))
                .andExpect(jsonPath("$.data.targetedRecommendations", hasSize(greaterThanOrEqualTo(1))));

        mockMvc.perform(get("/api/teacher/intelligence/students/" + studentUser.getId())
                        .header("Authorization", "Bearer " + teacherToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.studentEmail").value("intel-student@xebia.com"));

        // Unrelated teacher and students must be denied access to another student's intelligence report
        mockMvc.perform(get("/api/teacher/intelligence/students/" + studentUser.getId())
                        .header("Authorization", "Bearer " + otherTeacherToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/teacher/intelligence/dashboard")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isForbidden());

        // 6. Admin Platform Intelligence Overview
        mockMvc.perform(get("/api/admin/intelligence/overview")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.platformWide").value(true))
                .andExpect(jsonPath("$.data.students", hasSize(greaterThanOrEqualTo(1))));
    }

    private long createPublishedCourse(String title, Long categoryId, String lessonTitle) throws Exception {
        Map<String, Object> req = new LinkedHashMap<>();
        req.put("title", title);
        req.put("categoryId", categoryId);
        req.put("completionCriteria", "BOTH");
        req.put("certificateEnabled", true);

        MvcResult res = mockMvc.perform(post("/api/teacher/courses")
                        .header("Authorization", "Bearer " + teacherToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated()).andReturn();
        long courseId = objectMapper.readTree(res.getResponse().getContentAsString()).path("data").path("summary").path("id").asLong();

        MvcResult modRes = mockMvc.perform(post("/api/teacher/courses/" + courseId + "/modules")
                        .header("Authorization", "Bearer " + teacherToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Core Module\"}"))
                .andExpect(status().isCreated()).andReturn();
        long modId = objectMapper.readTree(modRes.getResponse().getContentAsString()).path("data").path("id").asLong();

        mockMvc.perform(post("/api/teacher/courses/" + courseId + "/modules/" + modId + "/lessons")
                        .header("Authorization", "Bearer " + teacherToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"" + lessonTitle + "\",\"lessonType\":\"TEXT\",\"durationMinutes\":15,\"textContent\":\"Study notes\"}"))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/teacher/courses/" + courseId + "/publish")
                        .header("Authorization", "Bearer " + teacherToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isOk());
        return courseId;
    }

    private long[] createSingleMcqQuiz(long courseId, String quizTitle) throws Exception {
        String body = """
                {
                  "title": "%s",
                  "courseId": %d,
                  "durationMinutes": 15,
                  "passingPercent": 60,
                  "maxAttempts": 3,
                  "status": "PUBLISHED",
                  "certificateEnabled": false,
                  "questions": [
                    {
                      "questionType": "MCQ",
                      "question": "Select the right option",
                      "marks": 10,
                      "options": [
                        { "optionLabel": "A", "optionText": "Correct", "isCorrect": true },
                        { "optionLabel": "B", "optionText": "Wrong", "isCorrect": false }
                      ]
                    }
                  ]
                }
                """.formatted(quizTitle, courseId);

        MvcResult res = mockMvc.perform(post("/api/teacher/quizzes")
                        .header("Authorization", "Bearer " + teacherToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated()).andReturn();
        JsonNode data = objectMapper.readTree(res.getResponse().getContentAsString()).path("data");
        long quizId = data.path("summary").path("id").asLong();
        JsonNode q0 = data.path("questions").get(0);
        long qId = q0.path("id").asLong();
        long correctOptId = q0.path("options").get(0).path("id").asLong();
        long wrongOptId = q0.path("options").get(1).path("id").asLong();
        return new long[]{quizId, qId, correctOptId, wrongOptId};
    }

    private void attachQuiz(long courseId, long quizId) throws Exception {
        mockMvc.perform(post("/api/teacher/courses/" + courseId + "/assessments/attach")
                        .header("Authorization", "Bearer " + teacherToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"quizId\":" + quizId + ",\"assessmentRole\":\"QUIZ\",\"requiredForCompletion\":true}"))
                .andExpect(status().isOk());
    }

    private void takeAndPublishQuiz(long[] quizMeta, boolean chooseCorrect) throws Exception {
        long quizId = quizMeta[0];
        long qId = quizMeta[1];
        long optId = chooseCorrect ? quizMeta[2] : quizMeta[3];

        MvcResult start = mockMvc.perform(post("/api/student/quizzes/" + quizId + "/start")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk()).andReturn();
        long attemptId = objectMapper.readTree(start.getResponse().getContentAsString())
                .path("data").path("attemptId").asLong();

        mockMvc.perform(post("/api/student/attempts/" + attemptId + "/submit")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"answers\":[{\"questionId\":" + qId + ",\"selectedOptionIds\":[" + optId + "]}],\"autoSubmitted\":false}"))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/teacher/evaluations/submissions/" + attemptId + "/publish")
                        .header("Authorization", "Bearer " + teacherToken))
                .andExpect(status().isOk());
    }
}
