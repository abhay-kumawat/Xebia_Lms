package com.abhay.lms;

import com.abhay.lms.entity.auth.*;
import com.abhay.lms.repository.InvitationRepository;
import com.abhay.lms.repository.RefreshTokenRepository;
import com.abhay.lms.repository.UserRepository;
import com.abhay.lms.security.GoogleTokenVerifierService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuthAndRbacIntegrationTest {

    @TestConfiguration
    static class MockGoogleVerifierConfig {
        static final Map<String, GoogleTokenVerifierService.GoogleUserInfo> TOKENS = new ConcurrentHashMap<>();

        @Bean
        @Primary
        GoogleTokenVerifierService mockGoogleTokenVerifierService() {
            return new GoogleTokenVerifierService() {
                @Override
                public GoogleUserInfo verifyIdToken(String idToken) {
                    GoogleUserInfo info = TOKENS.get(idToken);
                    if (info == null) {
                        throw new SecurityException("Invalid or expired Google ID token.");
                    }
                    if (!info.emailVerified()) {
                        throw new SecurityException("Google account email is not verified.");
                    }
                    return info;
                }

                @Override
                public boolean isConfigured() {
                    return true;
                }
            };
        }
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private InvitationRepository invitationRepository;

    @Autowired
    private RefreshTokenRepository refreshTokenRepository;

    @BeforeEach
    void setUp() {
        MockGoogleVerifierConfig.TOKENS.clear();
        MockGoogleVerifierConfig.TOKENS.put("token-bootstrap-admin",
                new GoogleTokenVerifierService.GoogleUserInfo("google-admin-1", "bootstrap-admin@gmail.com", "Bootstrap Admin", "https://pic.test/admin.png", true));
        MockGoogleVerifierConfig.TOKENS.put("token-student-new",
                new GoogleTokenVerifierService.GoogleUserInfo("google-student-1", "alice.student@gmail.com", "Alice Student", "https://pic.test/alice.png", true));
        MockGoogleVerifierConfig.TOKENS.put("token-teacher-uninvited",
                new GoogleTokenVerifierService.GoogleUserInfo("google-teacher-uninv", "stranger.teacher@gmail.com", "Stranger Teacher", "https://pic.test/stranger.png", true));
        MockGoogleVerifierConfig.TOKENS.put("token-teacher-invited",
                new GoogleTokenVerifierService.GoogleUserInfo("google-teacher-1", "invited.teacher@gmail.com", "Invited Teacher", "https://pic.test/teacher.png", true));
        MockGoogleVerifierConfig.TOKENS.put("token-teacher-wrong-email",
                new GoogleTokenVerifierService.GoogleUserInfo("google-teacher-wrong", "wrong.email@gmail.com", "Wrong Teacher", "https://pic.test/wrong.png", true));
        MockGoogleVerifierConfig.TOKENS.put("token-admin-unauth",
                new GoogleTokenVerifierService.GoogleUserInfo("google-admin-unauth", "rogue.admin@gmail.com", "Rogue Admin", "https://pic.test/rogue.png", true));

        // Keep seeded bootstrap admin clean, wipe test users/invitations between runs
        refreshTokenRepository.deleteAll();
        invitationRepository.deleteAll();
        userRepository.findAll().stream()
                .filter(u -> !"bootstrap-admin@gmail.com".equalsIgnoreCase(u.getEmail())
                        && !"admin@xebia.com".equalsIgnoreCase(u.getEmail())
                        && !"teacher@xebia.com".equalsIgnoreCase(u.getEmail())
                        && !"abhay.kumawat@xebia.com".equalsIgnoreCase(u.getEmail()))
                .forEach(userRepository::delete);
    }

    @Test
    void test1_newStudentGoogleRegistrationCreatesStudentOnly() throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/google")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "idToken", "token-student-new",
                                "portal", "STUDENT"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.accessToken", notNullValue()))
                .andExpect(jsonPath("$.data.user.email").value("alice.student@gmail.com"))
                .andExpect(jsonPath("$.data.user.role").value("STUDENT"))
                .andExpect(jsonPath("$.data.user.assignedPortal").value("STUDENT"))
                .andExpect(jsonPath("$.data.user.accountStatus").value("ACTIVE"))
                .andReturn();

        assertTrue(result.getResponse().getCookies().length >= 2);
        UserEntity saved = userRepository.findByEmailIgnoreCase("alice.student@gmail.com").orElseThrow();
        assertEquals("google-student-1", saved.getGoogleId());
        assertEquals(Role.STUDENT, saved.getRole());
    }

    @Test
    void test2_existingStudentGoogleLoginDoesNotCreateDuplicateUser() throws Exception {
        // First login creates student
        mockMvc.perform(post("/api/auth/google")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "idToken", "token-student-new",
                                "portal", "STUDENT"
                        ))))
                .andExpect(status().isOk());

        long countAfterFirst = userRepository.count();

        // Second login updates lastLoginAt cleanly without duplicating row
        MvcResult second = mockMvc.perform(post("/api/auth/google")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "idToken", "token-student-new",
                                "portal", "STUDENT"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.user.role").value("STUDENT"))
                .andReturn();

        assertEquals(countAfterFirst, userRepository.count());

        JsonNode root = objectMapper.readTree(second.getResponse().getContentAsString());
        String jwt = root.path("data").path("accessToken").asText();

        mockMvc.perform(get("/api/auth/me")
                        .header("Authorization", "Bearer " + jwt))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.email").value("alice.student@gmail.com"))
                .andExpect(jsonPath("$.data.role").value("STUDENT"));
    }

    @Test
    void test3_uninvitedTeacherGoogleLoginRejected403() throws Exception {
        mockMvc.perform(post("/api/auth/google")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "idToken", "token-teacher-uninvited",
                                "portal", "TEACHER"
                        ))))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message", containsString("invitation")));
    }

    @Test
    void test4_adminCreatesInvitationAndInvitedTeacherAcceptsViaGoogle() throws Exception {
        String adminJwt = loginGoogleAndGetToken("token-bootstrap-admin", "ADMIN", null);

        // Admin invites teacher
        MvcResult invResult = mockMvc.perform(post("/api/admin/invitations")
                        .header("Authorization", "Bearer " + adminJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "fullName", "Invited Teacher",
                                "email", "invited.teacher@gmail.com",
                                "role", "TEACHER",
                                "assignedPortal", "TEACHER"
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.invitation.email").value("invited.teacher@gmail.com"))
                .andExpect(jsonPath("$.data.invitation.status").value("PENDING"))
                .andReturn();

        String inviteLink = objectMapper.readTree(invResult.getResponse().getContentAsString())
                .path("data").path("inviteLink").asText();
        String rawInviteToken = inviteLink.substring(inviteLink.indexOf("token=") + 6);

        // Public verification endpoint shows invitation details
        mockMvc.perform(get("/api/auth/invitations/verify").param("token", rawInviteToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.email").value("invited.teacher@gmail.com"))
                .andExpect(jsonPath("$.data.role").value("TEACHER"));

        // Teacher accepts with Google Sign-In
        mockMvc.perform(post("/api/auth/google")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "idToken", "token-teacher-invited",
                                "portal", "TEACHER",
                                "inviteToken", rawInviteToken
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.user.role").value("TEACHER"))
                .andExpect(jsonPath("$.data.user.assignedPortal").value("TEACHER"))
                .andExpect(jsonPath("$.data.user.accountStatus").value("ACTIVE"));

        // Single-use token: second reuse attempt is rejected with 403
        mockMvc.perform(post("/api/auth/google")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "idToken", "token-teacher-invited",
                                "portal", "TEACHER",
                                "inviteToken", rawInviteToken
                        ))))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message", containsString("already been used")));
    }

    @Test
    void test5_teacherEmailMismatchAndExpiredInvitationRejected() throws Exception {
        String adminJwt = loginGoogleAndGetToken("token-bootstrap-admin", "ADMIN", null);

        MvcResult invResult = mockMvc.perform(post("/api/admin/invitations")
                        .header("Authorization", "Bearer " + adminJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "fullName", "Invited Teacher",
                                "email", "invited.teacher@gmail.com",
                                "role", "TEACHER",
                                "assignedPortal", "TEACHER"
                        ))))
                .andExpect(status().isCreated())
                .andReturn();

        String inviteLink = objectMapper.readTree(invResult.getResponse().getContentAsString())
                .path("data").path("inviteLink").asText();
        String rawInviteToken = inviteLink.substring(inviteLink.indexOf("token=") + 6);

        // Wrong Google email trying to redeem teacher invite
        mockMvc.perform(post("/api/auth/google")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "idToken", "token-teacher-wrong-email",
                                "portal", "TEACHER",
                                "inviteToken", rawInviteToken
                        ))))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message", containsString("does not match")));

        // Expire invitation directly in DB and verify rejection
        InvitationEntity inv = invitationRepository.findByEmailIgnoreCaseOrderByCreatedAtDesc("invited.teacher@gmail.com").get(0);
        inv.setExpiresAt(LocalDateTime.now().minusHours(2));
        invitationRepository.save(inv);

        mockMvc.perform(post("/api/auth/google")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "idToken", "token-teacher-invited",
                                "portal", "TEACHER",
                                "inviteToken", rawInviteToken
                        ))))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message", containsString("expired")));
    }

    @Test
    void test6_unauthorizedAdminGoogleLoginRejectedAndBootstrapAdminSucceeds() throws Exception {
        mockMvc.perform(post("/api/auth/google")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "idToken", "token-admin-unauth",
                                "portal", "ADMIN"
                        ))))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value("Administrator access required."));

        mockMvc.perform(post("/api/auth/google")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "idToken", "token-bootstrap-admin",
                                "portal", "ADMIN"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.user.role").value("ADMIN"));
    }

    @Test
    void test7_rbacMatrixStudentBlockedFromTeacherAndAdminTeacherBlockedFromAdmin() throws Exception {
        String studentJwt = loginGoogleAndGetToken("token-student-new", "STUDENT", null);

        // Student cannot access Teacher portal check or Admin endpoints
        mockMvc.perform(post("/api/auth/portal-check")
                        .header("Authorization", "Bearer " + studentJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"portal\":\"TEACHER\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value("You don't have permission to access this portal."));

        mockMvc.perform(get("/api/admin/users")
                        .header("Authorization", "Bearer " + studentJwt))
                .andExpect(status().isForbidden());

        // Provision invited teacher & check Teacher -> Admin access blocked
        String adminJwt = loginGoogleAndGetToken("token-bootstrap-admin", "ADMIN", null);
        MvcResult invResult = mockMvc.perform(post("/api/admin/invitations")
                        .header("Authorization", "Bearer " + adminJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "fullName", "Invited Teacher",
                                "email", "invited.teacher@gmail.com",
                                "role", "TEACHER"
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        String inviteLink = objectMapper.readTree(invResult.getResponse().getContentAsString())
                .path("data").path("inviteLink").asText();
        String rawInviteToken = inviteLink.substring(inviteLink.indexOf("token=") + 6);

        String teacherJwt = loginGoogleAndGetToken("token-teacher-invited", "TEACHER", rawInviteToken);

        mockMvc.perform(post("/api/auth/portal-check")
                        .header("Authorization", "Bearer " + teacherJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"portal\":\"ADMIN\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value("Administrator access required."));

        mockMvc.perform(get("/api/admin/users/stats")
                        .header("Authorization", "Bearer " + teacherJwt))
                .andExpect(status().isForbidden());
    }

    @Test
    void test8_deactivatedUserBlockedBothOnLoginAndExistingJwt() throws Exception {
        String adminJwt = loginGoogleAndGetToken("token-bootstrap-admin", "ADMIN", null);
        String studentJwt = loginGoogleAndGetToken("token-student-new", "STUDENT", null);
        Long studentId = userRepository.findByEmailIgnoreCase("alice.student@gmail.com").orElseThrow().getId();

        // Admin deactivates student
        mockMvc.perform(patch("/api/admin/users/" + studentId + "/status")
                        .header("Authorization", "Bearer " + adminJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"accountStatus\":\"INACTIVE\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.accountStatus").value("INACTIVE"));

        // Existing student JWT immediately fails authentication on protected endpoints
        mockMvc.perform(get("/api/auth/me")
                        .header("Authorization", "Bearer " + studentJwt))
                .andExpect(status().isUnauthorized());

        // New Google sign-in attempt by deactivated student returns 403
        mockMvc.perform(post("/api/auth/google")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "idToken", "token-student-new",
                                "portal", "STUDENT"
                        ))))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message", containsString("deactivated")));
    }

    @Test
    void test9_logoutRevokesRefreshTokenAndClearsSession() throws Exception {
        MvcResult loginRes = mockMvc.perform(post("/api/auth/google")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "idToken", "token-student-new",
                                "portal", "STUDENT"
                        ))))
                .andExpect(status().isOk())
                .andReturn();

        String refreshToken = objectMapper.readTree(loginRes.getResponse().getContentAsString())
                .path("data").path("refreshToken").asText();

        // Logout with refresh token
        MvcResult logoutRes = mockMvc.perform(post("/api/auth/logout")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("refreshToken", refreshToken))))
                .andExpect(status().isOk())
                .andReturn();

        Cookie accessCookie = logoutRes.getResponse().getCookie("xebia_access_token");
        assertNotNull(accessCookie);
        assertEquals(0, accessCookie.getMaxAge());

        // Refresh attempt with revoked token fails 401
        mockMvc.perform(post("/api/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("refreshToken", refreshToken))))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void test10_invalidGoogleTokenRejected401AndAdminStatsEndpointWorks() throws Exception {
        mockMvc.perform(post("/api/auth/google")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "idToken", "forged-google-token",
                                "portal", "STUDENT"
                        ))))
                .andExpect(status().isUnauthorized());

        String adminJwt = loginGoogleAndGetToken("token-bootstrap-admin", "ADMIN", null);
        mockMvc.perform(get("/api/admin/users/stats")
                        .header("Authorization", "Bearer " + adminJwt))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalUsers", greaterThanOrEqualTo(1)))
                .andExpect(jsonPath("$.data.totalAdmins", greaterThanOrEqualTo(1)));
    }

    private String loginGoogleAndGetToken(String idToken, String portal, String inviteToken) throws Exception {
        var payload = new java.util.HashMap<String, Object>();
        payload.put("idToken", idToken);
        payload.put("portal", portal);
        if (inviteToken != null) {
            payload.put("inviteToken", inviteToken);
        }
        MvcResult res = mockMvc.perform(post("/api/auth/google")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(payload)))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString())
                .path("data").path("accessToken").asText();
    }
}
