package com.abhay.lms.controller;

import com.abhay.lms.dto.hub.HubDtos.*;
import com.abhay.lms.entity.auth.UserEntity;
import com.abhay.lms.entity.hub.ChallengeDifficulty;
import com.abhay.lms.entity.hub.LearningEventType;
import com.abhay.lms.exception.ResourceNotFoundException;
import com.abhay.lms.repository.UserRepository;
import com.abhay.lms.response.ApiResponse;
import com.abhay.lms.security.AuthenticatedUserPrincipal;
import com.abhay.lms.service.AuditLogService;
import com.abhay.lms.service.CloudinaryService;
import com.abhay.lms.service.hub.*;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;

@RestController
@RequestMapping("/api")
public class LearningHubController {

    private final LearningHubService hubService;
    private final HubLearningTimelineService timelineService;
    private final KnowledgeGraphAndSkillService knowledgeAndSkillService;
    private final AiLearningAssistantService aiAssistantService;
    private final ChallengeArenaService challengeArenaService;
    private final CareerReadinessService careerReadinessService;
    private final HubGovernanceService governanceService;
    private final HubDemoDataService demoDataService;
    private final UserRepository userRepository;
    private final CloudinaryService cloudinaryService;
    private final AuditLogService auditLogService;

    public LearningHubController(
            LearningHubService hubService,
            HubLearningTimelineService timelineService,
            KnowledgeGraphAndSkillService knowledgeAndSkillService,
            AiLearningAssistantService aiAssistantService,
            ChallengeArenaService challengeArenaService,
            CareerReadinessService careerReadinessService,
            HubGovernanceService governanceService,
            HubDemoDataService demoDataService,
            UserRepository userRepository,
            CloudinaryService cloudinaryService,
            AuditLogService auditLogService
    ) {
        this.hubService = hubService;
        this.timelineService = timelineService;
        this.knowledgeAndSkillService = knowledgeAndSkillService;
        this.aiAssistantService = aiAssistantService;
        this.challengeArenaService = challengeArenaService;
        this.careerReadinessService = careerReadinessService;
        this.governanceService = governanceService;
        this.demoDataService = demoDataService;
        this.userRepository = userRepository;
        this.cloudinaryService = cloudinaryService;
        this.auditLogService = auditLogService;
    }

    // ── Module 1, 3, 4, 5: Student Learning Intelligence Hub ──────────────────

    @GetMapping("/student/hub/overview")
    @PreAuthorize("hasAnyRole('STUDENT', 'ADMIN')")
    public ResponseEntity<ApiResponse> getStudentOverview(Authentication auth) {
        AuthenticatedUserPrincipal actor = principal(auth);
        return ResponseEntity.ok(new ApiResponse("Learning Intelligence Hub overview loaded",
                hubService.getStudentHubOverview(actor.id(), actor)));
    }

    @GetMapping("/student/hub/timeline")
    @PreAuthorize("hasAnyRole('STUDENT', 'ADMIN')")
    public ResponseEntity<ApiResponse> getStudentTimeline(
            @RequestParam(value = "eventType", required = false) LearningEventType eventType,
            Authentication auth
    ) {
        AuthenticatedUserPrincipal actor = principal(auth);
        UserEntity student = userRepository.findById(actor.id())
                .orElseThrow(() -> new ResourceNotFoundException("Student not found"));
        List<LearningEventDto> events = timelineService.getChronologicalTimeline(student, eventType);
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("events", events);
        payload.put("streak", timelineService.buildStreakStats(actor.id(), events));
        payload.put("weeklyComparison", timelineService.buildWeeklyComparison(events));
        payload.put("monthlyComparison", timelineService.buildMonthlyComparison(events));
        return ResponseEntity.ok(new ApiResponse("Learning timeline loaded", payload));
    }

    @GetMapping("/student/hub/knowledge-graph")
    @PreAuthorize("hasAnyRole('STUDENT', 'ADMIN')")
    public ResponseEntity<ApiResponse> getStudentKnowledgeGraph(
            @RequestParam(value = "courseId", required = false) Long courseId,
            Authentication auth
    ) {
        AuthenticatedUserPrincipal actor = principal(auth);
        return ResponseEntity.ok(new ApiResponse("Knowledge graph loaded",
                knowledgeAndSkillService.getStudentKnowledgeGraph(actor.id(), courseId)));
    }

    @GetMapping("/student/hub/skills")
    @PreAuthorize("hasAnyRole('STUDENT', 'ADMIN')")
    public ResponseEntity<ApiResponse> getStudentSkills(Authentication auth) {
        AuthenticatedUserPrincipal actor = principal(auth);
        UserEntity student = userRepository.findById(actor.id())
                .orElseThrow(() -> new ResourceNotFoundException("Student not found"));
        return ResponseEntity.ok(new ApiResponse("Skill intelligence loaded",
                knowledgeAndSkillService.computeAndGetSkillIntelligence(student)));
    }

    // ── Module 2: AI Learning Assistant ───────────────────────────────────────

    @GetMapping("/student/hub/assistant/state")
    @PreAuthorize("hasAnyRole('STUDENT', 'ADMIN')")
    public ResponseEntity<ApiResponse> getAssistantState(Authentication auth) {
        return ResponseEntity.ok(new ApiResponse("AI Learning Assistant loaded",
                aiAssistantService.getAssistantState(principal(auth))));
    }

    @PostMapping("/student/hub/assistant/chat")
    @PreAuthorize("hasAnyRole('STUDENT', 'ADMIN')")
    public ResponseEntity<ApiResponse> chatWithAssistant(
            @RequestBody AiChatRequest req,
            Authentication auth
    ) {
        return ResponseEntity.ok(new ApiResponse("AI response generated",
                aiAssistantService.sendMessage(req, principal(auth))));
    }

    // ── Module 6: Challenge Arena (Student) ───────────────────────────────────

    @GetMapping("/student/hub/challenges")
    @PreAuthorize("hasAnyRole('STUDENT', 'ADMIN')")
    public ResponseEntity<ApiResponse> listStudentChallenges(
            @RequestParam(value = "category", required = false) String category,
            @RequestParam(value = "difficulty", required = false) ChallengeDifficulty difficulty,
            Authentication auth
    ) {
        return ResponseEntity.ok(new ApiResponse("Challenges loaded",
                challengeArenaService.listChallengesForStudent(principal(auth).id(), category, difficulty)));
    }

    @PostMapping("/student/hub/challenges/{challengeId}/register")
    @PreAuthorize("hasAnyRole('STUDENT', 'ADMIN')")
    public ResponseEntity<ApiResponse> registerChallenge(
            @PathVariable Long challengeId,
            Authentication auth
    ) {
        return ResponseEntity.ok(new ApiResponse("Registered for challenge",
                challengeArenaService.registerForChallenge(challengeId, principal(auth))));
    }

    @PostMapping("/student/hub/challenges/{challengeId}/submit")
    @PreAuthorize("hasAnyRole('STUDENT', 'ADMIN')")
    public ResponseEntity<ApiResponse> submitChallenge(
            @PathVariable Long challengeId,
            @RequestBody SubmitChallengeRequest req,
            Authentication auth
    ) {
        return ResponseEntity.ok(new ApiResponse("Challenge project submitted",
                challengeArenaService.submitChallengeProject(challengeId, req, principal(auth))));
    }

    @PostMapping("/student/hub/challenges/upload-doc")
    @PreAuthorize("hasAnyRole('STUDENT', 'ADMIN')")
    public ResponseEntity<ApiResponse> uploadChallengeDoc(
            @RequestParam("file") MultipartFile file,
            Authentication auth
    ) throws IOException {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Documentation file is empty.");
        }
        String orig = file.getOriginalFilename() != null ? file.getOriginalFilename() : "documentation.pdf";
        String ext = orig.contains(".") ? orig.substring(orig.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT) : "";
        if (!Set.of("pdf", "doc", "docx", "txt", "md", "zip").contains(ext)) {
            throw new IllegalArgumentException("Allowed documentation formats: PDF, DOC, DOCX, TXT, MD, ZIP.");
        }
        if (file.getSize() > 20L * 1024 * 1024) {
            throw new IllegalArgumentException("Documentation file cannot exceed 20 MB.");
        }
        String storageKey = "challenges/student-" + principal(auth).id() + "-" + UUID.randomUUID() + "." + ext;
        String url = "/uploads/" + storageKey;
        if (cloudinaryService != null && cloudinaryService.isConfigured()) {
            try {
                Map<String, Object> up = cloudinaryService.uploadFile(file);
                if (up != null && up.get("secure_url") != null) {
                    url = String.valueOf(up.get("secure_url"));
                    storageKey = String.valueOf(up.getOrDefault("public_id", storageKey));
                }
            } catch (Exception ignored) {
                Path target = Paths.get("uploads", storageKey);
                Files.createDirectories(target.getParent());
                Files.write(target, file.getBytes());
            }
        } else {
            Path target = Paths.get("uploads", storageKey);
            Files.createDirectories(target.getParent());
            Files.write(target, file.getBytes());
        }
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("url", url);
        data.put("name", orig);
        data.put("storageKey", storageKey);
        return ResponseEntity.ok(new ApiResponse("Project documentation uploaded", data));
    }

    @GetMapping("/student/hub/challenges/leaderboard")
    @PreAuthorize("hasAnyRole('STUDENT', 'ADMIN')")
    public ResponseEntity<ApiResponse> studentChallengeLeaderboard() {
        return ResponseEntity.ok(new ApiResponse("Challenge leaderboard loaded",
                challengeArenaService.getLeaderboard()));
    }

    // ── Module 7: Career Readiness ────────────────────────────────────────────

    @GetMapping("/student/hub/career-readiness")
    @PreAuthorize("hasAnyRole('STUDENT', 'ADMIN')")
    public ResponseEntity<ApiResponse> getCareerReadiness(Authentication auth) {
        return ResponseEntity.ok(new ApiResponse("Career readiness computed",
                careerReadinessService.getCareerReadiness(principal(auth).id())));
    }

    @PutMapping("/student/hub/career-readiness/target-role")
    @PreAuthorize("hasAnyRole('STUDENT', 'ADMIN')")
    public ResponseEntity<ApiResponse> selectTargetRole(
            @RequestBody SelectTargetRoleRequest req,
            Authentication auth
    ) {
        return ResponseEntity.ok(new ApiResponse("Target career role updated",
                careerReadinessService.selectTargetRole(req.roleKey(), principal(auth))));
    }

    @PostMapping("/student/hub/career-readiness/resume")
    @PreAuthorize("hasAnyRole('STUDENT', 'ADMIN')")
    public ResponseEntity<ApiResponse> uploadResume(
            @RequestParam("file") MultipartFile file,
            Authentication auth
    ) throws IOException {
        return ResponseEntity.ok(new ApiResponse("Resume analyzed and skills extracted",
                careerReadinessService.uploadAndAnalyzeResume(file, principal(auth))));
    }

    // ── Module 8: Teacher Hub Endpoints ───────────────────────────────────────

    @GetMapping("/teacher/hub/courses/{courseId}/knowledge-graph")
    @PreAuthorize("hasAnyRole('TEACHER', 'ADMIN')")
    public ResponseEntity<ApiResponse> getTeacherCourseKnowledgeGraph(
            @PathVariable Long courseId,
            Authentication auth
    ) {
        return ResponseEntity.ok(new ApiResponse("Course knowledge graph loaded",
                knowledgeAndSkillService.getCourseKnowledgeGraphForInstructor(courseId, principal(auth))));
    }

    @PostMapping("/teacher/hub/knowledge-graph/topics")
    @PreAuthorize("hasAnyRole('TEACHER', 'ADMIN')")
    public ResponseEntity<ApiResponse> createKnowledgeTopic(
            @RequestBody CreateKnowledgeTopicRequest req,
            Authentication auth
    ) {
        return new ResponseEntity<>(
                new ApiResponse("Knowledge Graph topic created",
                        knowledgeAndSkillService.createTopicNode(req, principal(auth))),
                HttpStatus.CREATED
        );
    }

    @PostMapping("/teacher/hub/knowledge-graph/edges")
    @PreAuthorize("hasAnyRole('TEACHER', 'ADMIN')")
    public ResponseEntity<ApiResponse> createKnowledgeEdge(
            @RequestBody CreateKnowledgeEdgeRequest req,
            Authentication auth
    ) {
        return new ResponseEntity<>(
                new ApiResponse("Knowledge Graph prerequisite edge linked",
                        knowledgeAndSkillService.createTopicEdge(req, principal(auth))),
                HttpStatus.CREATED
        );
    }

    @PostMapping("/teacher/hub/courses/{courseId}/ai-generate")
    @PreAuthorize("hasAnyRole('TEACHER', 'ADMIN')")
    public ResponseEntity<ApiResponse> generateTeacherContentFromMaterial(
            @PathVariable Long courseId,
            @RequestParam(value = "file", required = false) MultipartFile file,
            @RequestParam(value = "notesText", required = false) String notesText,
            @RequestParam(value = "saveTopicsToGraph", defaultValue = "true") boolean saveTopicsToGraph,
            Authentication auth
    ) throws IOException {
        return ResponseEntity.ok(new ApiResponse("AI-assisted course drafts generated",
                aiAssistantService.generateDraftsFromMaterial(courseId, file, notesText, saveTopicsToGraph, principal(auth))));
    }

    @GetMapping("/teacher/hub/challenges")
    @PreAuthorize("hasAnyRole('TEACHER', 'ADMIN')")
    public ResponseEntity<ApiResponse> listTeacherChallenges(Authentication auth) {
        return ResponseEntity.ok(new ApiResponse("Instructor challenges loaded",
                challengeArenaService.listChallengesForInstructor(principal(auth))));
    }

    @PostMapping("/teacher/hub/challenges")
    @PreAuthorize("hasAnyRole('TEACHER', 'ADMIN')")
    public ResponseEntity<ApiResponse> createChallenge(
            @RequestBody CreateChallengeRequest req,
            Authentication auth
    ) {
        return new ResponseEntity<>(
                new ApiResponse("Challenge created", challengeArenaService.createChallenge(req, principal(auth))),
                HttpStatus.CREATED
        );
    }

    @GetMapping("/teacher/hub/challenges/submissions")
    @PreAuthorize("hasAnyRole('TEACHER', 'ADMIN')")
    public ResponseEntity<ApiResponse> listChallengeSubmissions(
            @RequestParam(value = "challengeId", required = false) Long challengeId,
            Authentication auth
    ) {
        return ResponseEntity.ok(new ApiResponse("Challenge submissions loaded",
                challengeArenaService.listSubmissionsForInstructor(challengeId, principal(auth))));
    }

    @PostMapping("/teacher/hub/challenges/submissions/{submissionId}/evaluate")
    @PreAuthorize("hasAnyRole('TEACHER', 'ADMIN')")
    public ResponseEntity<ApiResponse> evaluateChallengeSubmission(
            @PathVariable Long submissionId,
            @RequestBody EvaluateChallengeSubmissionRequest req,
            Authentication auth
    ) {
        return ResponseEntity.ok(new ApiResponse("Challenge submission evaluated",
                challengeArenaService.evaluateSubmission(submissionId, req, principal(auth))));
    }

    @GetMapping("/teacher/hub/challenges/leaderboard")
    @PreAuthorize("hasAnyRole('TEACHER', 'ADMIN')")
    public ResponseEntity<ApiResponse> teacherChallengeLeaderboard() {
        return ResponseEntity.ok(new ApiResponse("Challenge leaderboard loaded",
                challengeArenaService.getLeaderboard()));
    }

    // ── Module 9: Admin Hub Governance & Reports ──────────────────────────────

    @GetMapping("/admin/hub/governance")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse> getAdminGovernance(Authentication auth) {
        return ResponseEntity.ok(new ApiResponse("Admin Learning Intelligence Hub loaded",
                hubService.getAdminHubGovernance(principal(auth))));
    }

    @PutMapping("/admin/hub/ai-config")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse> updateAiFeatureConfig(
            @RequestBody AiFeatureConfigDto req,
            Authentication auth
    ) {
        return ResponseEntity.ok(new ApiResponse("AI feature governance updated",
                governanceService.updateAiConfig(req, principal(auth))));
    }

    @GetMapping("/admin/hub/reports/export")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<byte[]> exportPlatformHubReport(Authentication auth) {
        AdminHubGovernanceResponse data = hubService.getAdminHubGovernance(principal(auth));
        StringBuilder csv = new StringBuilder();
        csv.append("CourseID,CourseTitle,Category,Status,Enrollments,AvgProgressPercent,AvgQuizPercent\n");
        for (CoursePerformanceStatDto c : data.coursePerformance()) {
            csv.append(c.courseId()).append(',')
                    .append(escapeCsv(c.title())).append(',')
                    .append(escapeCsv(c.categoryName())).append(',')
                    .append(c.status()).append(',')
                    .append(c.enrollmentsCount()).append(',')
                    .append(c.avgProgressPercent()).append(',')
                    .append(c.avgQuizPercent()).append('\n');
        }
        auditLogService.log(principal(auth), "EXPORT_HUB_REPORT", "AdminHubReport", "courses",
                "Exported " + data.coursePerformance().size() + " course performance rows");

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.parseMediaType("text/csv"));
        headers.setContentDisposition(ContentDisposition.attachment().filename("xebia-learning-intelligence-report.csv").build());
        return new ResponseEntity<>(csv.toString().getBytes(StandardCharsets.UTF_8), headers, HttpStatus.OK);
    }

    @PostMapping("/student/hub/seed-demo")
    @PreAuthorize("hasAnyRole('STUDENT', 'ADMIN')")
    public ResponseEntity<ApiResponse> seedStudentDemo(Authentication auth) {
        AuthenticatedUserPrincipal actor = principal(auth);
        return ResponseEntity.ok(new ApiResponse("Faculty presentation demo data populated",
                demoDataService.seedDemoEcosystem(actor.id(), actor)));
    }

    @PostMapping("/teacher/hub/seed-demo")
    @PreAuthorize("hasAnyRole('TEACHER', 'ADMIN')")
    public ResponseEntity<ApiResponse> seedTeacherDemo(Authentication auth) {
        return ResponseEntity.ok(new ApiResponse("Faculty presentation cohort data populated",
                demoDataService.seedDemoEcosystem(null, principal(auth))));
    }

    @PostMapping("/admin/hub/seed-demo")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse> seedAdminDemo(Authentication auth) {
        return ResponseEntity.ok(new ApiResponse("Platform presentation demo data populated",
                demoDataService.seedDemoEcosystem(null, principal(auth))));
    }

    private String escapeCsv(String v) {
        if (v == null) return "\"\"";
        return "\"" + v.replace("\"", "\"\"") + "\"";
    }

    private AuthenticatedUserPrincipal principal(Authentication auth) {
        return (AuthenticatedUserPrincipal) auth.getPrincipal();
    }
}
