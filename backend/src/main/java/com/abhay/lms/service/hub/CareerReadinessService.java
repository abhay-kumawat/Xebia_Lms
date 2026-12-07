package com.abhay.lms.service.hub;

import com.abhay.lms.dto.hub.HubDtos.*;
import com.abhay.lms.entity.auth.UserEntity;
import com.abhay.lms.entity.hub.*;
import com.abhay.lms.entity.learning.CourseEntity;
import com.abhay.lms.entity.learning.CourseStatus;
import com.abhay.lms.exception.ResourceNotFoundException;
import com.abhay.lms.repository.CourseRepository;
import com.abhay.lms.repository.UserRepository;
import com.abhay.lms.repository.hub.*;
import com.abhay.lms.security.AuthenticatedUserPrincipal;
import com.abhay.lms.service.CloudinaryService;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class CareerReadinessService {

    private static final String DISCLAIMER =
            "Readiness Score reflects verified LMS evidence and resume skill alignment across weighted role competencies. It is an educational diagnostic and does not guarantee employment.";

    private final CareerRoleTemplateRepository roleTemplateRepository;
    private final CareerProfileRepository careerProfileRepository;
    private final ResumeExtractedSkillRepository resumeSkillRepository;
    private final SkillRepository skillRepository;
    private final CourseRepository courseRepository;
    private final UserRepository userRepository;
    private final HubGovernanceService governanceService;
    private final KnowledgeGraphAndSkillService skillService;
    private final ChallengeArenaService challengeArenaService;
    private final HubLearningTimelineService timelineService;
    private final DocumentTextExtractor textExtractor;
    private final CloudinaryService cloudinaryService;
    private final ObjectMapper objectMapper;

    public CareerReadinessService(
            CareerRoleTemplateRepository roleTemplateRepository,
            CareerProfileRepository careerProfileRepository,
            ResumeExtractedSkillRepository resumeSkillRepository,
            SkillRepository skillRepository,
            CourseRepository courseRepository,
            UserRepository userRepository,
            HubGovernanceService governanceService,
            KnowledgeGraphAndSkillService skillService,
            ChallengeArenaService challengeArenaService,
            HubLearningTimelineService timelineService,
            DocumentTextExtractor textExtractor,
            CloudinaryService cloudinaryService,
            ObjectMapper objectMapper
    ) {
        this.roleTemplateRepository = roleTemplateRepository;
        this.careerProfileRepository = careerProfileRepository;
        this.resumeSkillRepository = resumeSkillRepository;
        this.skillRepository = skillRepository;
        this.courseRepository = courseRepository;
        this.userRepository = userRepository;
        this.governanceService = governanceService;
        this.skillService = skillService;
        this.challengeArenaService = challengeArenaService;
        this.timelineService = timelineService;
        this.textExtractor = textExtractor;
        this.cloudinaryService = cloudinaryService;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public CareerReadinessResponse selectTargetRole(String roleKey, AuthenticatedUserPrincipal student) {
        ensureEnabled();
        List<CareerRoleTemplateEntity> roles = governanceService.ensureDefaultCareerRoles();
        CareerRoleTemplateEntity chosen = roles.stream()
                .filter(r -> r.getRoleKey().equalsIgnoreCase(roleKey))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Unknown career role key: " + roleKey));

        CareerProfileEntity profile = getOrCreateProfile(student.id(), chosen);
        profile.setTargetRoleKey(chosen.getRoleKey());
        profile.setTargetRoleTitle(chosen.getTitle());
        careerProfileRepository.save(profile);

        return getCareerReadiness(student.id());
    }

    @Transactional
    public CareerReadinessResponse uploadAndAnalyzeResume(MultipartFile file, AuthenticatedUserPrincipal student) throws IOException {
        ensureEnabled();
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Please select a resume file to upload.");
        }
        String origName = file.getOriginalFilename() != null ? file.getOriginalFilename() : "resume.pdf";
        String ext = origName.contains(".") ? origName.substring(origName.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT) : "";
        if (!Set.of("pdf", "doc", "docx", "txt", "md").contains(ext)) {
            throw new IllegalArgumentException("Allowed resume formats: PDF, DOC, DOCX, TXT, MD.");
        }
        if (file.getSize() > 10L * 1024 * 1024) {
            throw new IllegalArgumentException("Resume size must not exceed 10 MB.");
        }

        String text = textExtractor.extractText(file);
        List<String> catalogSkillNames = skillRepository.findAll().stream().map(SkillEntity::getName).toList();
        List<String> extractedSkills = textExtractor.extractKnownSkills(text + " " + origName, catalogSkillNames);

        // Store resume privately
        String storageKey = "resumes/student-" + student.id() + "-" + UUID.randomUUID() + "." + ext;
        String storedUrl = "/uploads/" + storageKey;
        if (cloudinaryService != null && cloudinaryService.isConfigured()) {
            try {
                Map<String, Object> up = cloudinaryService.uploadFile(file);
                if (up != null && up.get("secure_url") != null) {
                    storedUrl = String.valueOf(up.get("secure_url"));
                    storageKey = String.valueOf(up.getOrDefault("public_id", storageKey));
                }
            } catch (Exception ignored) {
                saveLocalResume(file, storageKey);
            }
        } else {
            saveLocalResume(file, storageKey);
        }

        List<CareerRoleTemplateEntity> roles = governanceService.ensureDefaultCareerRoles();
        CareerProfileEntity profile = getOrCreateProfile(student.id(), roles.get(0));
        profile.setResumeFileName(origName);
        profile.setResumeUrl(storedUrl);
        profile.setResumeStorageKey(storageKey);
        profile.setResumeUploadedAt(LocalDateTime.now());
        String snippet = text != null ? text.replaceAll("\\s+", " ").trim() : "";
        profile.setExtractedTextSnippet(snippet.length() > 800 ? snippet.substring(0, 800) : snippet);
        careerProfileRepository.save(profile);

        resumeSkillRepository.deleteByCareerProfileId(profile.getId());
        for (String skill : extractedSkills) {
            resumeSkillRepository.save(ResumeExtractedSkillEntity.builder()
                    .careerProfile(profile)
                    .studentId(student.id())
                    .skillName(skill)
                    .matchedSource("RESUME_TEXT")
                    .confidenceLabel("VERIFIED_IN_RESUME")
                    .build());
        }

        timelineService.recordEvent(
                student.id(),
                LearningEventType.RESUME_ANALYSIS,
                "Analyzed Resume for Career Readiness",
                "Extracted " + extractedSkills.size() + " skill(s) from " + origName,
                null,
                "RESUME-" + profile.getId(),
                null,
                5
        );

        return getCareerReadiness(student.id());
    }

    @Transactional
    public CareerReadinessResponse getCareerReadiness(Long studentId) {
        ensureEnabled();
        UserEntity student = userRepository.findById(studentId)
                .orElseThrow(() -> new ResourceNotFoundException("Student not found: " + studentId));
        List<CareerRoleTemplateEntity> roles = governanceService.ensureDefaultCareerRoles();
        CareerProfileEntity profile = getOrCreateProfile(studentId, roles.get(0));

        CareerRoleTemplateEntity targetRole = roles.stream()
                .filter(r -> r.getRoleKey().equalsIgnoreCase(profile.getTargetRoleKey()))
                .findFirst()
                .orElse(roles.get(0));

        SkillIntelligenceResponse skillIntel = skillService.computeAndGetSkillIntelligence(student);
        List<String> resumeSkills = resumeSkillRepository.findByStudentIdOrderByExtractedAtDesc(studentId)
                .stream().map(ResumeExtractedSkillEntity::getSkillName).distinct().toList();
        Set<String> resumeLower = resumeSkills.stream().map(s -> s.toLowerCase(Locale.ROOT)).collect(Collectors.toSet());

        Map<String, SkillRadarPoint> lmsBySkillLower = new HashMap<>();
        for (SkillRadarPoint p : skillIntel.radarSkills()) {
            lmsBySkillLower.put(p.skillName().toLowerCase(Locale.ROOT), p);
        }

        List<RoleSkillRequirementDto> comparison = new ArrayList<>();
        List<RoleSkillRequirementDto> gaps = new ArrayList<>();
        double totalWeight = 0.0;
        double earnedWeight = 0.0;

        for (String entry : targetRole.getRequiredSkillsCsv().split(",")) {
            String[] parts = entry.trim().split(":");
            if (parts.length == 0 || parts[0].isBlank()) continue;
            String reqSkill = parts[0].trim();
            double targetPct = parts.length > 1 ? parseDoubleSafe(parts[1], 75.0) : 75.0;

            String reqLow = reqSkill.toLowerCase(Locale.ROOT);
            SkillRadarPoint exactOrFuzzy = findMatchingLmsSkill(reqLow, skillIntel.radarSkills());
            double lmsPct = exactOrFuzzy != null ? exactOrFuzzy.scorePercent() : 0.0;
            boolean inResume = resumeLower.stream().anyMatch(r -> r.contains(reqLow) || reqLow.contains(r));

            double combinedPct;
            String source;
            if (lmsPct > 0 && inResume) {
                combinedPct = Math.min(100.0, Math.max(lmsPct, 55.0) + 10.0);
                source = "LMS Evidence (" + lmsPct + "%) + Resume";
            } else if (lmsPct > 0) {
                combinedPct = lmsPct;
                source = "LMS Evidence (" + exactOrFuzzy.evidenceSummary() + ")";
            } else if (inResume) {
                combinedPct = 55.0; // Self-declared on resume, pending LMS verification
                source = "Detected in Resume (unverified in LMS)";
            } else {
                combinedPct = 0.0;
                source = "No LMS or Resume evidence yet";
            }
            combinedPct = Math.round(combinedPct * 10.0) / 10.0;

            String status = combinedPct >= targetPct ? "MET"
                    : (combinedPct >= 45.0 ? "PARTIAL" : "GAP");

            totalWeight += targetPct;
            earnedWeight += Math.min(targetPct, combinedPct);

            RoleSkillRequirementDto row = new RoleSkillRequirementDto(reqSkill, targetPct, combinedPct, status, source);
            comparison.add(row);
            if (!"MET".equals(status)) {
                gaps.add(row);
            }
        }

        double readiness = totalWeight > 0 ? Math.round((earnedWeight * 1000.0) / totalWeight) / 10.0 : 0.0;
        long metCount = comparison.stream().filter(c -> "MET".equals(c.status())).count();
        long partialCount = comparison.stream().filter(c -> "PARTIAL".equals(c.status())).count();
        String breakdown = String.format(Locale.US,
                "Weighted Role Alignment: sum(min(StudentSkill, Target)) / sum(Target) = %.1f%% (%d Met, %d Partial, %d Gap across %d role skills; Resume contributes 55%% baseline pending LMS verification).",
                readiness, metCount, partialCount, Math.max(0, comparison.size() - metCount - partialCount), comparison.size());

        profile.setReadinessScore(readiness);
        profile.setReadinessFormulaBreakdown(breakdown);
        careerProfileRepository.save(profile);

        // Recommend published LMS courses matching any GAP or PARTIAL skills
        Set<String> gapNames = gaps.stream().map(g -> g.skillName().toLowerCase(Locale.ROOT)).collect(Collectors.toSet());
        List<RecommendedCatalogCourseDto> recCourses = new ArrayList<>();
        for (CourseEntity c : courseRepository.findAllWithCategory()) {
            if (c.getCourseStatus() != CourseStatus.PUBLISHED || !Boolean.TRUE.equals(c.getIsActive())) continue;
            String corpus = (safe(c.getTitle()) + " " + safe(c.getShortDescription()) + " " + safe(c.getPrimaryKeyword()) + " "
                    + (c.getCategory() != null ? c.getCategory().getName() : "")).toLowerCase(Locale.ROOT);
            List<String> matched = gaps.stream()
                    .map(RoleSkillRequirementDto::skillName)
                    .filter(sk -> corpus.contains(sk.toLowerCase(Locale.ROOT)))
                    .toList();
            if (!matched.isEmpty() || (gapNames.isEmpty() && recCourses.size() < 2)) {
                recCourses.add(new RecommendedCatalogCourseDto(
                        c.getId(), c.getTitle(), c.getLevel(),
                        c.getCategory() != null ? c.getCategory().getName() : "Enterprise Track",
                        matched.isEmpty() ? List.of(targetRole.getTrack()) : matched,
                        "/student/courses/" + c.getId()
                ));
            }
        }

        // Recommend open Challenges matching gaps
        List<ChallengeSummaryDto> allChallenges = Boolean.TRUE.equals(governanceService.getOrCreateAiConfig().getChallengeArenaEnabled())
                ? challengeArenaService.listChallengesForStudent(studentId, null, null)
                : List.of();
        List<ChallengeSummaryDto> recChallenges = allChallenges.stream()
                .filter(ch -> {
                    String chCorpus = (ch.title() + " " + ch.category() + " " + String.join(" ", ch.skillTags())).toLowerCase(Locale.ROOT);
                    return gapNames.stream().anyMatch(chCorpus::contains);
                })
                .limit(4)
                .toList();
        if (recChallenges.isEmpty()) {
            recChallenges = allChallenges.stream().limit(3).toList();
        }

        // Interview prep roadmap tailored to gaps + role topics
        List<InterviewPrepStepDto> roadmap = buildInterviewRoadmap(targetRole, gaps);

        List<CareerRoleOptionDto> availableRoles = roles.stream()
                .map(r -> new CareerRoleOptionDto(
                        r.getRoleKey(),
                        r.getTitle(),
                        r.getTrack(),
                        r.getDescription(),
                        Arrays.stream(r.getRequiredSkillsCsv().split(","))
                                .map(p -> p.split(":")[0].trim())
                                .filter(s -> !s.isBlank()).toList()
                )).toList();

        return new CareerReadinessResponse(
                targetRole.getRoleKey(),
                targetRole.getTitle(),
                readiness,
                breakdown,
                DISCLAIMER,
                profile.getResumeFileName(),
                profile.getResumeUrl(),
                profile.getResumeUploadedAt(),
                resumeSkills,
                comparison,
                gaps,
                recCourses.stream().limit(5).toList(),
                recChallenges,
                roadmap,
                availableRoles
        );
    }

    private List<InterviewPrepStepDto> buildInterviewRoadmap(CareerRoleTemplateEntity role, List<RoleSkillRequirementDto> gaps) {
        List<InterviewPrepStepDto> steps = new ArrayList<>();
        int idx = 1;
        for (RoleSkillRequirementDto gap : gaps.stream().limit(3).toList()) {
            steps.add(new InterviewPrepStepDto(
                    "Phase " + idx++,
                    "Close Skill Gap: " + gap.skillName(),
                    "GAP".equals(gap.status()) ? "HIGH" : "MEDIUM",
                    "Complete an LMS module/quiz or Challenge project demonstrating " + gap.skillName() + " above " + (int) gap.targetPercent() + "%.",
                    gap.evidenceSource()
            ));
        }
        List<String> roleTopics = readJsonStrings(role.getInterviewTopicsJson());
        for (String topic : roleTopics.stream().limit(3).toList()) {
            steps.add(new InterviewPrepStepDto(
                    "Phase " + idx++,
                    topic,
                    "CORE",
                    "Use AI Assistant (Socratic or Practice Questions mode) to rehearse architecture trade-offs for " + topic + ".",
                    "Core technical interview competency for " + role.getTitle()
            ));
        }
        return steps;
    }

    private SkillRadarPoint findMatchingLmsSkill(String reqLow, List<SkillRadarPoint> radar) {
        return radar.stream()
                .filter(p -> p.skillName().toLowerCase(Locale.ROOT).contains(reqLow) || reqLow.contains(p.skillName().toLowerCase(Locale.ROOT)))
                .max(Comparator.comparingDouble(SkillRadarPoint::scorePercent))
                .orElse(null);
    }

    private CareerProfileEntity getOrCreateProfile(Long studentId, CareerRoleTemplateEntity defaultRole) {
        return careerProfileRepository.findByStudentId(studentId).orElseGet(() ->
                careerProfileRepository.save(CareerProfileEntity.builder()
                        .studentId(studentId)
                        .targetRoleKey(defaultRole.getRoleKey())
                        .targetRoleTitle(defaultRole.getTitle())
                        .readinessScore(0.0)
                        .build()));
    }

    private void saveLocalResume(MultipartFile file, String storageKey) throws IOException {
        Path p = Paths.get("uploads", storageKey);
        Files.createDirectories(p.getParent());
        Files.write(p, file.getBytes());
    }

    private void ensureEnabled() {
        if (!Boolean.TRUE.equals(governanceService.getOrCreateAiConfig().getCareerReadinessEnabled())) {
            throw new AccessDeniedException("Career Readiness module has been disabled by Administrator.");
        }
    }

    private List<String> readJsonStrings(String json) {
        if (json == null || json.isBlank()) return List.of();
        try {
            return objectMapper.readValue(json, new TypeReference<>() {});
        } catch (Exception e) {
            return List.of();
        }
    }

    private double parseDoubleSafe(String s, double fallback) {
        try { return Double.parseDouble(s.trim()); } catch (Exception e) { return fallback; }
    }

    private String safe(String s) { return s == null ? "" : s; }
}
