package com.abhay.lms;

import com.abhay.lms.entity.auth.AccountStatus;
import com.abhay.lms.entity.auth.PortalType;
import com.abhay.lms.entity.auth.Role;
import com.abhay.lms.entity.auth.UserEntity;
import com.abhay.lms.entity.learning.CategoryEntity;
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
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.nio.charset.StandardCharsets;
import java.util.*;

import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class CourseWorkflowE2ETest {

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
    @Autowired private QuizAttemptRepository attemptRepository;
    @Autowired private QuizResultRepository resultRepository;
    @Autowired private IssuedCertificateRepository certificateRepository;
    @Autowired private JwtService jwtService;

    private UserEntity adminUser;
    private UserEntity teacherUser;
    private UserEntity otherTeacher;
    private UserEntity studentUser;
    private CategoryEntity category;
    private String adminToken;
    private String teacherToken;
    private String otherTeacherToken;
    private String studentToken;

    @BeforeEach
    void setup() {
        certificateRepository.deleteAll();
        resultRepository.deleteAll();
        attemptRepository.deleteAll();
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

        adminUser = ensureUser("course-admin@xebia.com", "Course Admin", Role.ADMIN, PortalType.ADMIN);
        teacherUser = ensureUser("course-teacher@xebia.com", "Prof. Aarav", Role.TEACHER, PortalType.TEACHER);
        otherTeacher = ensureUser("other-teacher@xebia.com", "Other Teacher", Role.TEACHER, PortalType.TEACHER);
        studentUser = ensureUser("course-student@xebia.com", "Riya Learner", Role.STUDENT, PortalType.STUDENT);

        category = categoryRepository.findAll().stream().findFirst().orElseGet(() ->
                categoryRepository.save(CategoryEntity.builder()
                        .name("Cloud Engineering")
                        .description("Cloud and DevOps courses")
                        .isActive(true)
                        .build()));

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
    void completeCourseBuilderToCertificateWorkflow() throws Exception {
        // 1. Reject unsafe upload type (.exe) and allow valid PNG thumbnail + MP4/PDF uploads
        MockMultipartFile badFile = new MockMultipartFile("file", "malware.exe", "application/octet-stream", new byte[]{1, 2, 3});
        mockMvc.perform(multipart("/api/media/upload")
                        .file(badFile)
                        .header("Authorization", "Bearer " + teacherToken))
                .andExpect(status().isBadRequest());

        MockMultipartFile thumbFile = new MockMultipartFile("file", "thumb.png", "image/png", new byte[]{10, 20, 30, 40});
        MvcResult thumbRes = mockMvc.perform(multipart("/api/media/upload")
                        .file(thumbFile)
                        .param("category", "thumbnail")
                        .header("Authorization", "Bearer " + teacherToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.url", not(emptyOrNullString())))
                .andReturn();
        String thumbUrl = objectMapper.readTree(thumbRes.getResponse().getContentAsString()).path("data").path("url").asText();

        MockMultipartFile videoFile = new MockMultipartFile("file", "intro.mp4", "video/mp4", new byte[]{1, 2, 3, 4, 5});
        MvcResult videoRes = mockMvc.perform(multipart("/api/media/upload")
                        .file(videoFile)
                        .param("category", "video")
                        .header("Authorization", "Bearer " + teacherToken))
                .andExpect(status().isOk())
                .andReturn();
        String videoUrl = objectMapper.readTree(videoRes.getResponse().getContentAsString()).path("data").path("url").asText();

        MockMultipartFile pdfFile = new MockMultipartFile("file", "notes.pdf", "application/pdf", "%PDF-1.4\n".getBytes(StandardCharsets.UTF_8));
        MvcResult pdfRes = mockMvc.perform(multipart("/api/media/upload")
                        .file(pdfFile)
                        .param("category", "document")
                        .header("Authorization", "Bearer " + teacherToken))
                .andExpect(status().isOk())
                .andReturn();
        String pdfUrl = objectMapper.readTree(pdfRes.getResponse().getContentAsString()).path("data").path("url").asText();

        // 2. Teacher creates a draft course (Step 1)
        Map<String, Object> createCourseReq = new LinkedHashMap<>();
        createCourseReq.put("title", "Kubernetes & Cloud Native Mastery");
        createCourseReq.put("shortDescription", "Hands-on production Kubernetes");
        createCourseReq.put("description", "Full multi-module curriculum");
        createCourseReq.put("categoryId", category.getId());
        createCourseReq.put("thumbnail", thumbUrl);
        createCourseReq.put("level", "Intermediate");
        createCourseReq.put("language", "English");
        createCourseReq.put("duration", "4 Weeks");
        createCourseReq.put("instructorName", "Prof. Aarav");
        createCourseReq.put("learningOutcomes", "Deploy and scale workloads");
        createCourseReq.put("prerequisites", "Docker basics");
        createCourseReq.put("targetAudience", "DevOps Engineers");
        createCourseReq.put("completionCriteria", "BOTH");
        createCourseReq.put("certificateEnabled", true);

        MvcResult courseCreatedRes = mockMvc.perform(post("/api/teacher/courses")
                        .header("Authorization", "Bearer " + teacherToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createCourseReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.summary.courseStatus").value("DRAFT"))
                .andReturn();
        long courseId = objectMapper.readTree(courseCreatedRes.getResponse().getContentAsString()).path("data").path("summary").path("id").asLong();

        // RBAC check: another teacher cannot edit Prof. Aarav's course; students cannot create courses
        mockMvc.perform(post("/api/teacher/courses")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createCourseReq)))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/teacher/courses/" + courseId)
                        .header("Authorization", "Bearer " + otherTeacherToken))
                .andExpect(status().isForbidden());

        // 3. Teacher creates modules & adds video + PDF lessons (Steps 2 & 3)
        MvcResult mod1Res = mockMvc.perform(post("/api/teacher/courses/" + courseId + "/modules")
                        .header("Authorization", "Bearer " + teacherToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Container Foundations\",\"description\":\"Core concepts\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        long mod1Id = objectMapper.readTree(mod1Res.getResponse().getContentAsString()).path("data").path("id").asLong();

        MvcResult mod2Res = mockMvc.perform(post("/api/teacher/courses/" + courseId + "/modules")
                        .header("Authorization", "Bearer " + teacherToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Kubernetes Orchestration\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        long mod2Id = objectMapper.readTree(mod2Res.getResponse().getContentAsString()).path("data").path("id").asLong();

        // Reorder modules
        mockMvc.perform(put("/api/teacher/courses/" + courseId + "/modules/reorder")
                        .header("Authorization", "Bearer " + teacherToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"orderedIds\":[" + mod1Id + "," + mod2Id + "]}"))
                .andExpect(status().isOk());

        // Add MP4 video lesson + PDF resource in module 1
        Map<String, Object> lesson1Req = new LinkedHashMap<>();
        lesson1Req.put("title", "Container Architecture Video");
        lesson1Req.put("lessonType", "VIDEO_MP4");
        lesson1Req.put("durationMinutes", 20);
        lesson1Req.put("contentUrl", videoUrl);
        lesson1Req.put("fileName", "intro.mp4");
        lesson1Req.put("resources", List.of(Map.of(
                "title", "Lecture Notes PDF",
                "resourceType", "PDF",
                "fileUrl", pdfUrl,
                "fileName", "notes.pdf"
        )));

        MvcResult l1Res = mockMvc.perform(post("/api/teacher/courses/" + courseId + "/modules/" + mod1Id + "/lessons")
                        .header("Authorization", "Bearer " + teacherToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(lesson1Req)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.resources", hasSize(1)))
                .andReturn();
        long lesson1Id = objectMapper.readTree(l1Res.getResponse().getContentAsString()).path("data").path("id").asLong();

        // Add PDF lesson in module 2
        Map<String, Object> lesson2Req = new LinkedHashMap<>();
        lesson2Req.put("title", "Pod Networking Guide");
        lesson2Req.put("lessonType", "PDF");
        lesson2Req.put("durationMinutes", 15);
        lesson2Req.put("contentUrl", pdfUrl);
        lesson2Req.put("fileName", "notes.pdf");

        MvcResult l2Res = mockMvc.perform(post("/api/teacher/courses/" + courseId + "/modules/" + mod2Id + "/lessons")
                        .header("Authorization", "Bearer " + teacherToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(lesson2Req)))
                .andExpect(status().isCreated())
                .andReturn();
        long lesson2Id = objectMapper.readTree(l2Res.getResponse().getContentAsString()).path("data").path("id").asLong();

        // 4. Create a graded Quiz with 1 MCQ and attach it to the course (Step 4)
        String quizBody = """
                {
                  "title": "Kubernetes Readiness Check",
                  "courseId": %d,
                  "description": "Verify core concepts",
                  "durationMinutes": 20,
                  "passingPercent": 60,
                  "maxAttempts": 2,
                  "status": "PUBLISHED",
                  "certificateEnabled": false,
                  "questions": [
                    {
                      "questionType": "MCQ",
                      "question": "Which object manages replicated Pods?",
                      "marks": 10,
                      "options": [
                        { "optionLabel": "A", "optionText": "Deployment", "isCorrect": true },
                        { "optionLabel": "B", "optionText": "ConfigMap", "isCorrect": false }
                      ]
                    }
                  ]
                }
                """.formatted(courseId);

        MvcResult quizRes = mockMvc.perform(post("/api/teacher/quizzes")
                        .header("Authorization", "Bearer " + teacherToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(quizBody))
                .andExpect(status().isCreated())
                .andReturn();
        JsonNode quizJson = objectMapper.readTree(quizRes.getResponse().getContentAsString()).path("data");
        long quizId = quizJson.path("summary").path("id").asLong();
        long qId = quizJson.path("questions").get(0).path("id").asLong();
        long correctOptId = quizJson.path("questions").get(0).path("options").get(0).path("id").asLong();

        mockMvc.perform(post("/api/teacher/courses/" + courseId + "/assessments/attach")
                        .header("Authorization", "Bearer " + teacherToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"quizId\":" + quizId + ",\"assessmentRole\":\"QUIZ\",\"requiredForCompletion\":true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.quizId").value(quizId));

        // 5. Draft courses are NOT visible in student catalog & un-enrolled students cannot access learning player
        mockMvc.perform(get("/api/student/courses/catalog")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data", hasSize(0)));

        mockMvc.perform(get("/api/student/courses/" + courseId + "/learn")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isForbidden());

        // 6. Publish course (Step 6)
        mockMvc.perform(post("/api/teacher/courses/" + courseId + "/publish")
                        .header("Authorization", "Bearer " + teacherToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"changeSummary\":\"Initial release\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.summary.courseStatus").value("PUBLISHED"))
                .andExpect(jsonPath("$.data.versionHistory", hasSize(greaterThanOrEqualTo(2))));

        // 7. Student discovers course in catalog & enrolls (duplicate enrollment rejected)
        mockMvc.perform(get("/api/student/courses/catalog")
                        .param("search", "Kubernetes")
                        .param("level", "Intermediate")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].id").value(courseId));

        mockMvc.perform(post("/api/student/courses/" + courseId + "/enroll")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.enrollmentStatus").value("ENROLLED"));

        // Prevent duplicate enrollment
        mockMvc.perform(post("/api/student/courses/" + courseId + "/enroll")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());

        // 8. Student opens Learning Player and completes both lessons
        mockMvc.perform(get("/api/student/courses/" + courseId + "/learn")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalLessonsCount").value(2));

        mockMvc.perform(post("/api/student/courses/" + courseId + "/lessons/" + lesson1Id + "/progress")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"completed\":true,\"timeSpentDeltaSeconds\":120}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.completedLessonsCount").value(1))
                .andExpect(jsonPath("$.data.courseCompleted").value(false));

        mockMvc.perform(post("/api/student/courses/" + courseId + "/lessons/" + lesson2Id + "/progress")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"completed\":true,\"timeSpentDeltaSeconds\":90}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.completedLessonsCount").value(2))
                .andExpect(jsonPath("$.data.completedModulesCount").value(2))
                // BOTH criteria requires passing the attached quiz as well!
                .andExpect(jsonPath("$.data.courseCompleted").value(false));

        // 9. Student starts, submits, and passes the attached quiz; Teacher publishes result
        MvcResult startRes = mockMvc.perform(post("/api/student/quizzes/" + quizId + "/start")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andReturn();
        long attemptId = objectMapper.readTree(startRes.getResponse().getContentAsString()).path("data").path("attemptId").asLong();

        mockMvc.perform(post("/api/student/attempts/" + attemptId + "/submit")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"answers\":[{\"questionId\":" + qId + ",\"selectedOptionIds\":[" + correctOptId + "]}],\"autoSubmitted\":false}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("AUTO_GRADED"));

        mockMvc.perform(post("/api/teacher/evaluations/submissions/" + attemptId + "/publish")
                        .header("Authorization", "Bearer " + teacherToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("PUBLISHED"))
                .andExpect(jsonPath("$.data.passed").value(true));

        // 10. Course completion & Course Completion Certificate should now be auto-issued!
        MvcResult playerAfterQuiz = mockMvc.perform(get("/api/student/courses/" + courseId + "/learn")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.courseCompleted").value(true))
                .andExpect(jsonPath("$.data.passedQuizzesCount").value(1))
                .andExpect(jsonPath("$.data.certificateId", not(emptyOrNullString())))
                .andReturn();
        String certCode = objectMapper.readTree(playerAfterQuiz.getResponse().getContentAsString())
                .path("data").path("certificateId").asText();
        assertNotNull(certCode);

        // Verify certificate PDF download & public QR verification
        byte[] pdfBytes = mockMvc.perform(get("/api/student/certificates/" + certCode + "/pdf")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF))
                .andReturn().getResponse().getContentAsByteArray();
        assertTrue(pdfBytes.length > 500);

        mockMvc.perform(get("/api/certificates/verify/" + certCode))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("VALID"))
                .andExpect(jsonPath("$.data.studentName").value("Riya Learner"));

        // 11. Teacher & Admin Course Analytics & Admin Governance checks
        mockMvc.perform(get("/api/teacher/courses/analytics")
                        .header("Authorization", "Bearer " + teacherToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.publishedCourses").value(1))
                .andExpect(jsonPath("$.data.overallCompletionRatePercent").value(100.0));

        mockMvc.perform(get("/api/admin/courses-governance/overview")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.allCourses", hasSize(1)));

        mockMvc.perform(post("/api/admin/courses-governance/" + courseId + "/archive")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.courseStatus").value("ARCHIVED"));
    }
}
