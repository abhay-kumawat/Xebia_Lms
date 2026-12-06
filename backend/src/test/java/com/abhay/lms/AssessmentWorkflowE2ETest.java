package com.abhay.lms;

import com.abhay.lms.entity.auth.AccountStatus;
import com.abhay.lms.entity.auth.PortalType;
import com.abhay.lms.entity.auth.Role;
import com.abhay.lms.entity.auth.UserEntity;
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

import java.util.*;

import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AssessmentWorkflowE2ETest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private IssuedCertificateRepository certificateRepository;

    @Autowired
    private QuizResultRepository resultRepository;

    @Autowired
    private QuestionFeedbackRepository feedbackRepository;

    @Autowired
    private EvaluationRecordRepository evaluationRepository;

    @Autowired
    private StudentAnswerRepository answerRepository;

    @Autowired
    private QuizAttemptRepository attemptRepository;

    @Autowired
    private QuizAssignmentStudentRepository assignmentStudentRepository;

    @Autowired
    private QuizAssignmentRepository assignmentRepository;

    @Autowired
    private QuizRepository quizRepository;

    @Autowired
    private NotificationRepository notificationRepository;

    private UserEntity adminUser;
    private UserEntity teacherUser;
    private UserEntity passingStudent;
    private UserEntity failingStudent;
    private UserEntity unassignedStudent;

    private String adminToken;
    private String teacherToken;
    private String passingStudentToken;
    private String failingStudentToken;
    private String unassignedStudentToken;

    @BeforeEach
    void setUp() {
        certificateRepository.deleteAll();
        resultRepository.deleteAll();
        feedbackRepository.deleteAll();
        evaluationRepository.deleteAll();
        answerRepository.deleteAll();
        attemptRepository.deleteAll();
        assignmentStudentRepository.deleteAll();
        assignmentRepository.deleteAll();
        quizRepository.deleteAll();
        notificationRepository.deleteAll();

        adminUser = ensureUser("e2e-admin@xebia.com", "E2E Admin", Role.ADMIN, PortalType.ADMIN);
        teacherUser = ensureUser("e2e-teacher@xebia.com", "Prof. E2E Teacher", Role.TEACHER, PortalType.TEACHER);
        passingStudent = ensureUser("pass-student@gmail.com", "Passing Learner", Role.STUDENT, PortalType.STUDENT);
        failingStudent = ensureUser("fail-student@gmail.com", "Failing Learner", Role.STUDENT, PortalType.STUDENT);
        unassignedStudent = ensureUser("outsider-student@gmail.com", "Outsider Learner", Role.STUDENT, PortalType.STUDENT);

        adminToken = jwtService.generateAccessToken(adminUser);
        teacherToken = jwtService.generateAccessToken(teacherUser);
        passingStudentToken = jwtService.generateAccessToken(passingStudent);
        failingStudentToken = jwtService.generateAccessToken(failingStudent);
        unassignedStudentToken = jwtService.generateAccessToken(unassignedStudent);
    }

    private UserEntity ensureUser(String email, String name, Role role, PortalType portal) {
        return userRepository.findByEmailIgnoreCase(email).orElseGet(() ->
                userRepository.save(UserEntity.builder()
                        .email(email)
                        .fullName(name)
                        .role(role)
                        .assignedPortal(portal)
                        .accountStatus(AccountStatus.ACTIVE)
                        .emailVerified(true)
                        .portalAccessRevoked(false)
                        .build())
        );
    }

    @Test
    void fullEndToEndAssessmentEvaluationCertificateAndRevocationWorkflow() throws Exception {
        // 1. Teacher creates a mixed objective + subjective Quiz as DRAFT
        Map<String, Object> createPayload = Map.ofEntries(
                Map.entry("title", "Cloud Native Architecture Assessment"),
                Map.entry("course", "Docker & Kubernetes Mastery"),
                Map.entry("description", "Mixed objective and subjective assessment"),
                Map.entry("instructions", "Answer all questions within 25 minutes."),
                Map.entry("durationMinutes", 25),
                Map.entry("passingPercent", 60),
                Map.entry("maxAttempts", 2),
                Map.entry("status", "DRAFT"),
                Map.entry("certificateEnabled", true),
                Map.entry("questions", List.of(
                        Map.of(
                                "questionType", "MCQ",
                                "question", "Which object manages rolling updates in Kubernetes?",
                                "marks", 2,
                                "explanation", "Deployment manages ReplicaSets and rolling updates.",
                                "options", List.of(
                                        Map.of("optionText", "Deployment", "isCorrect", true),
                                        Map.of("optionText", "ConfigMap", "isCorrect", false)
                                )
                        ),
                        Map.of(
                                "questionType", "MULTI_SELECT",
                                "question", "Select valid Kubernetes probes:",
                                "marks", 4,
                                "explanation", "Liveness and Readiness are valid probe types.",
                                "options", List.of(
                                        Map.of("optionText", "Liveness", "isCorrect", true),
                                        Map.of("optionText", "Readiness", "isCorrect", true),
                                        Map.of("optionText", "Bandwidth", "isCorrect", false)
                                )
                        ),
                        Map.of(
                                "questionType", "TRUE_FALSE",
                                "question", "Docker volumes persist after container deletion.",
                                "marks", 2,
                                "options", List.of(
                                        Map.of("optionText", "True", "isCorrect", true),
                                        Map.of("optionText", "False", "isCorrect", false)
                                )
                        ),
                        Map.of(
                                "questionType", "SHORT_ANSWER",
                                "question", "Explain the role of an Ingress controller.",
                                "marks", 4
                        ),
                        Map.of(
                                "questionType", "FILE_UPLOAD",
                                "question", "Upload your architecture diagram.",
                                "marks", 3
                        )
                ))
        );

        MvcResult createRes = mockMvc.perform(post("/api/teacher/quizzes")
                        .header("Authorization", "Bearer " + teacherToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createPayload)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.summary.totalMarks").value(15))
                .andExpect(jsonPath("$.data.summary.status").value("DRAFT"))
                .andExpect(jsonPath("$.data.questions", hasSize(5)))
                .andReturn();

        JsonNode createdQuizJson = objectMapper.readTree(createRes.getResponse().getContentAsString()).path("data");
        long quizId = createdQuizJson.path("summary").path("id").asLong();
        JsonNode qNodes = createdQuizJson.path("questions");

        long q1Id = qNodes.get(0).path("id").asLong();
        long q1CorrectOpt = qNodes.get(0).path("options").get(0).path("id").asLong();
        long q1WrongOpt = qNodes.get(0).path("options").get(1).path("id").asLong();

        long q2Id = qNodes.get(1).path("id").asLong();
        long q2Correct1 = qNodes.get(1).path("options").get(0).path("id").asLong();
        long q2Correct2 = qNodes.get(1).path("options").get(1).path("id").asLong();
        long q2WrongOpt = qNodes.get(1).path("options").get(2).path("id").asLong();

        long q3Id = qNodes.get(2).path("id").asLong();
        long q3CorrectOpt = qNodes.get(2).path("options").get(0).path("id").asLong();
        long q3WrongOpt = qNodes.get(2).path("options").get(1).path("id").asLong();

        long q4Id = qNodes.get(3).path("id").asLong();
        long q5Id = qNodes.get(4).path("id").asLong();

        // Duplicate & delete draft test
        MvcResult dupRes = mockMvc.perform(post("/api/teacher/quizzes/" + quizId + "/duplicate")
                        .header("Authorization", "Bearer " + teacherToken))
                .andExpect(status().isCreated())
                .andReturn();
        long dupQuizId = objectMapper.readTree(dupRes.getResponse().getContentAsString())
                .path("data").path("summary").path("id").asLong();
        mockMvc.perform(delete("/api/teacher/quizzes/" + dupQuizId)
                        .header("Authorization", "Bearer " + teacherToken))
                .andExpect(status().isOk());

        // 2. Teacher publishes quiz & assigns to passingStudent + failingStudent
        mockMvc.perform(post("/api/teacher/quizzes/" + quizId + "/publish")
                        .header("Authorization", "Bearer " + teacherToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.summary.status").value("PUBLISHED"));

        mockMvc.perform(post("/api/teacher/quizzes/" + quizId + "/assign")
                        .header("Authorization", "Bearer " + teacherToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "assignmentType", "STUDENTS",
                                "studentIds", List.of(passingStudent.getId(), failingStudent.getId()),
                                "notes", "Complete before weekend"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.newlyAssignedStudents").value(2));

        // 3. Unassigned student is blocked from starting quiz (HTTP 403)
        mockMvc.perform(post("/api/student/quizzes/" + quizId + "/start")
                        .header("Authorization", "Bearer " + unassignedStudentToken))
                .andExpect(status().isForbidden());

        // 4. Assigned student receives QUIZ_ASSIGNED notification
        mockMvc.perform(get("/api/notifications")
                        .header("Authorization", "Bearer " + passingStudentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.unreadCount", greaterThanOrEqualTo(1)));

        // 5. Passing student starts attempt — verify answer key is NOT exposed during attempt
        MvcResult startRes = mockMvc.perform(post("/api/student/quizzes/" + quizId + "/start")
                        .header("Authorization", "Bearer " + passingStudentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("IN_PROGRESS"))
                .andExpect(jsonPath("$.data.answers[0].options[0].isCorrect").value(nullValue()))
                .andExpect(jsonPath("$.data.answers[0].explanation").value(nullValue()))
                .andReturn();
        long passingAttemptId = objectMapper.readTree(startRes.getResponse().getContentAsString())
                .path("data").path("attemptId").asLong();

        // 6. Auto-save answer & submit attempt (all 3 objective correct = 8/8 auto marks, 2 subjective pending)
        mockMvc.perform(put("/api/student/attempts/" + passingAttemptId + "/answers")
                        .header("Authorization", "Bearer " + passingStudentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "questionId", q1Id,
                                "selectedOptionIds", List.of(q1CorrectOpt),
                                "markedForReview", true
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.saved").value(true));

        mockMvc.perform(post("/api/student/attempts/" + passingAttemptId + "/submit")
                        .header("Authorization", "Bearer " + passingStudentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "answers", List.of(
                                        Map.of("questionId", q2Id, "selectedOptionIds", List.of(q2Correct1, q2Correct2)),
                                        Map.of("questionId", q3Id, "selectedOptionIds", List.of(q3CorrectOpt)),
                                        Map.of("questionId", q4Id, "textAnswer", "Ingress manages HTTP/HTTPS routing into cluster services."),
                                        Map.of("questionId", q5Id, "fileUrl", "/uploads/arch.pdf", "fileName", "arch.pdf")
                                )
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("PENDING_TEACHER_EVALUATION"))
                .andExpect(jsonPath("$.data.locked").value(true))
                // Student MUST NOT see unpublished marks!
                .andExpect(jsonPath("$.data.obtainedMarks").value(nullValue()))
                .andExpect(jsonPath("$.data.resultPublished").value(false));

        // Duplicate submit attempt must be rejected
        mockMvc.perform(post("/api/student/attempts/" + passingAttemptId + "/submit")
                        .header("Authorization", "Bearer " + passingStudentToken))
                .andExpect(status().isBadRequest());

        // 7. Failing student attempts & gets all objective wrong (0/8)
        MvcResult failStart = mockMvc.perform(post("/api/student/quizzes/" + quizId + "/start")
                        .header("Authorization", "Bearer " + failingStudentToken))
                .andExpect(status().isOk())
                .andReturn();
        long failingAttemptId = objectMapper.readTree(failStart.getResponse().getContentAsString())
                .path("data").path("attemptId").asLong();

        mockMvc.perform(post("/api/student/attempts/" + failingAttemptId + "/submit")
                        .header("Authorization", "Bearer " + failingStudentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "answers", List.of(
                                        Map.of("questionId", q1Id, "selectedOptionIds", List.of(q1WrongOpt)),
                                        Map.of("questionId", q2Id, "selectedOptionIds", List.of(q2WrongOpt)),
                                        Map.of("questionId", q3Id, "selectedOptionIds", List.of(q3WrongOpt)),
                                        Map.of("questionId", q4Id, "textAnswer", "Not sure")
                                )
                        ))))
                .andExpect(status().isOk());

        // 8. Teacher checks Evaluation Center stats & submissions (sees autoGradedMarks=8.0 for passing student)
        mockMvc.perform(get("/api/teacher/evaluations/stats")
                        .header("Authorization", "Bearer " + teacherToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalAssignedStudents").value(2))
                .andExpect(jsonPath("$.data.totalSubmissions").value(2))
                .andExpect(jsonPath("$.data.pendingEvaluation").value(2));

        // Student cannot access Teacher evaluation API -> 403
        mockMvc.perform(get("/api/teacher/evaluations/submissions")
                        .header("Authorization", "Bearer " + passingStudentToken))
                .andExpect(status().isForbidden());

        // 9. Teacher saves DRAFT evaluation, then finalizes & publishes passing student's evaluation (8 + 4 + 2 = 14 / 15 = 93.33%)
        mockMvc.perform(post("/api/teacher/evaluations/submissions/" + passingAttemptId)
                        .header("Authorization", "Bearer " + teacherToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "questionGrades", List.of(
                                        Map.of("questionId", q4Id, "marksAwarded", 4.0, "comment", "Clear explanation"),
                                        Map.of("questionId", q5Id, "marksAwarded", 2.0, "comment", "Good diagram")
                                ),
                                "overallFeedback", "Well done!",
                                "saveAsDraft", true,
                                "publishImmediately", false
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("UNDER_EVALUATION"))
                .andExpect(jsonPath("$.data.obtainedMarks").value(14.0));

        // Still hidden from student while evaluation is draft!
        mockMvc.perform(get("/api/student/attempts/" + passingAttemptId)
                        .header("Authorization", "Bearer " + passingStudentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.obtainedMarks").value(nullValue()));

        // Teacher finalizes and publishes
        MvcResult pubRes = mockMvc.perform(post("/api/teacher/evaluations/submissions/" + passingAttemptId)
                        .header("Authorization", "Bearer " + teacherToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "questionGrades", List.of(
                                        Map.of("questionId", q4Id, "marksAwarded", 4.0, "comment", "Clear explanation"),
                                        Map.of("questionId", q5Id, "marksAwarded", 2.0, "comment", "Good diagram")
                                ),
                                "overallFeedback", "Excellent mastery of Kubernetes.",
                                "saveAsDraft", false,
                                "publishImmediately", true
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("PUBLISHED"))
                .andExpect(jsonPath("$.data.passed").value(true))
                .andExpect(jsonPath("$.data.certificateId", startsWith("XEB-2026-")))
                .andReturn();

        String certId = objectMapper.readTree(pubRes.getResponse().getContentAsString())
                .path("data").path("certificateId").asText();

        // Failing student evaluated with low marks (1 / 15) & published -> FAILED, NO certificate
        mockMvc.perform(post("/api/teacher/evaluations/submissions/" + failingAttemptId)
                        .header("Authorization", "Bearer " + teacherToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "questionGrades", List.of(Map.of("questionId", q4Id, "marksAwarded", 1.0, "comment", "Needs review")),
                                "overallFeedback", "Please review Kubernetes basics and retry.",
                                "saveAsDraft", false,
                                "publishImmediately", true
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.passed").value(false))
                .andExpect(jsonPath("$.data.certificateId").value(nullValue()));

        // Student sees published result & certificate card
        mockMvc.perform(get("/api/student/certificates")
                        .header("Authorization", "Bearer " + passingStudentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.certificates", hasSize(1)))
                .andExpect(jsonPath("$.data.certificates[0].certificateId").value(certId))
                .andExpect(jsonPath("$.data.stats.totalCertificates").value(1));

        // Passing student downloads PDF -> valid %PDF binary
        MvcResult pdfRes = mockMvc.perform(get("/api/student/certificates/" + certId + "/pdf")
                        .header("Authorization", "Bearer " + passingStudentToken))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF))
                .andReturn();
        byte[] pdfBytes = pdfRes.getResponse().getContentAsByteArray();
        assertTrue(pdfBytes.length > 500);
        assertEquals("%PDF", new String(pdfBytes, 0, 4));

        // Another student cannot download passingStudent's certificate -> 403
        mockMvc.perform(get("/api/student/certificates/" + certId + "/pdf")
                        .header("Authorization", "Bearer " + failingStudentToken))
                .andExpect(status().isForbidden());

        // 12. Public QR verification endpoint returns VALID without leaking student email
        MvcResult verifyRes = mockMvc.perform(get("/api/certificates/verify/" + certId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.certificateId").value(certId))
                .andExpect(jsonPath("$.data.studentName").value("Passing Learner"))
                .andExpect(jsonPath("$.data.status").value("VALID"))
                .andReturn();
        assertFalse(verifyRes.getResponse().getContentAsString().contains("pass-student@gmail.com"));

        // 13. Admin revokes certificate -> public verify shows REVOKED -> Admin reissues -> new VALID certificate + Audit logs
        mockMvc.perform(post("/api/admin/certificates/" + certId + "/revoke")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\":\"Compliance audit review\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("REVOKED"));

        mockMvc.perform(get("/api/certificates/verify/" + certId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("REVOKED"))
                .andExpect(jsonPath("$.data.statusReason", containsString("Compliance audit review")));

        MvcResult reissueRes = mockMvc.perform(post("/api/admin/certificates/" + certId + "/reissue")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("VALID"))
                .andReturn();
        String newCertId = objectMapper.readTree(reissueRes.getResponse().getContentAsString())
                .path("data").path("certificateId").asText();
        assertNotEquals(certId, newCertId);

        mockMvc.perform(get("/api/admin/audit-logs")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content", hasSize(greaterThanOrEqualTo(4))));
    }
}
