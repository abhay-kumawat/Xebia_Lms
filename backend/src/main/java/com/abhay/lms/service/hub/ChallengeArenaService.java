package com.abhay.lms.service.hub;

import com.abhay.lms.dto.hub.HubDtos.*;
import com.abhay.lms.entity.auth.Role;
import com.abhay.lms.entity.auth.UserEntity;
import com.abhay.lms.entity.hub.*;
import com.abhay.lms.entity.learning.CourseEntity;
import com.abhay.lms.entity.learning.NotificationType;
import com.abhay.lms.exception.ResourceNotFoundException;
import com.abhay.lms.repository.CourseRepository;
import com.abhay.lms.repository.UserRepository;
import com.abhay.lms.repository.hub.*;
import com.abhay.lms.security.AuthenticatedUserPrincipal;
import com.abhay.lms.service.AuditLogService;
import com.abhay.lms.service.NotificationService;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class ChallengeArenaService {

    private final ChallengeRepository challengeRepository;
    private final ChallengeRegistrationRepository registrationRepository;
    private final ChallengeSubmissionRepository submissionRepository;
    private final CourseRepository courseRepository;
    private final UserRepository userRepository;
    private final SkillSnapshotRepository skillSnapshotRepository;
    private final HubGovernanceService governanceService;
    private final HubLearningTimelineService timelineService;
    private final AuditLogService auditLogService;
    private final NotificationService notificationService;

    public ChallengeArenaService(
            ChallengeRepository challengeRepository,
            ChallengeRegistrationRepository registrationRepository,
            ChallengeSubmissionRepository submissionRepository,
            CourseRepository courseRepository,
            UserRepository userRepository,
            SkillSnapshotRepository skillSnapshotRepository,
            HubGovernanceService governanceService,
            HubLearningTimelineService timelineService,
            AuditLogService auditLogService,
            NotificationService notificationService
    ) {
        this.challengeRepository = challengeRepository;
        this.registrationRepository = registrationRepository;
        this.submissionRepository = submissionRepository;
        this.courseRepository = courseRepository;
        this.userRepository = userRepository;
        this.skillSnapshotRepository = skillSnapshotRepository;
        this.governanceService = governanceService;
        this.timelineService = timelineService;
        this.auditLogService = auditLogService;
        this.notificationService = notificationService;
    }

    public List<ChallengeSummaryDto> listChallengesForStudent(Long studentId, String category, ChallengeDifficulty difficulty) {
        ensureChallengeArenaEnabled();
        Map<Long, String> courseTitles = courseRepository.findAll().stream()
                .collect(Collectors.toMap(CourseEntity::getId, CourseEntity::getTitle, (a, b) -> a));
        Set<Long> registeredIds = registrationRepository.findByStudentId(studentId).stream()
                .map(r -> r.getChallenge().getId()).collect(Collectors.toSet());
        Map<Long, ChallengeSubmissionEntity> mySubs = new HashMap<>();
        for (ChallengeSubmissionEntity sub : submissionRepository.findByStudentIdOrderBySubmittedAtDesc(studentId)) {
            mySubs.putIfAbsent(sub.getChallenge().getId(), sub);
        }
        UserEntity student = userRepository.findById(studentId).orElse(null);

        return challengeRepository.findAllByOrderByCreatedAtDesc().stream()
                .filter(c -> c.getStatus() == ChallengeStatus.OPEN || registeredIds.contains(c.getId()))
                .filter(c -> category == null || category.isBlank() || category.equalsIgnoreCase(c.getCategory()))
                .filter(c -> difficulty == null || difficulty == c.getDifficulty())
                .map(c -> toSummary(
                        c,
                        courseTitles.get(c.getCourseId()),
                        registeredIds.contains(c.getId()),
                        mySubs.get(c.getId()),
                        student
                ))
                .toList();
    }

    public List<ChallengeSummaryDto> listChallengesForInstructor(AuthenticatedUserPrincipal actor) {
        Map<Long, String> courseTitles = courseRepository.findAll().stream()
                .collect(Collectors.toMap(CourseEntity::getId, CourseEntity::getTitle, (a, b) -> a));
        List<ChallengeEntity> list = actor.role() == Role.ADMIN
                ? challengeRepository.findAllByOrderByCreatedAtDesc()
                : challengeRepository.findByCreatedByIdOrderByCreatedAtDesc(actor.id());
        return list.stream()
                .map(c -> toSummary(c, courseTitles.get(c.getCourseId()), false, null, null))
                .toList();
    }

    @Transactional
    public ChallengeSummaryDto createChallenge(CreateChallengeRequest req, AuthenticatedUserPrincipal actor) {
        if (req.title() == null || req.title().isBlank()) {
            throw new IllegalArgumentException("Challenge title is required.");
        }
        if (req.description() == null || req.description().isBlank()) {
            throw new IllegalArgumentException("Challenge description is required.");
        }
        String slug = ("challenge-" + req.title() + "-" + UUID.randomUUID().toString().substring(0, 6))
                .toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9-]+", "-");
        ChallengeEntity saved = challengeRepository.save(ChallengeEntity.builder()
                .title(req.title().trim())
                .slug(slug)
                .category(req.category() != null && !req.category().isBlank() ? req.category().trim() : "Engineering")
                .difficulty(req.difficulty() != null ? req.difficulty() : ChallengeDifficulty.INTERMEDIATE)
                .description(req.description().trim())
                .instructions(req.instructions() != null && !req.instructions().isBlank() ? req.instructions().trim() : req.description().trim())
                .courseId(req.courseId())
                .skillTags(req.skillTags() != null ? req.skillTags().trim() : req.category())
                .maxScore(req.maxScore() != null && req.maxScore() > 0 ? req.maxScore() : 100)
                .deadline(req.deadline())
                .status(req.status() != null ? req.status() : ChallengeStatus.OPEN)
                .createdById(actor.id())
                .createdByName(actor.fullName())
                .build());

        auditLogService.log(actor, "CREATE_CHALLENGE", "Challenge", String.valueOf(saved.getId()), saved.getTitle());
        String courseTitle = saved.getCourseId() != null
                ? courseRepository.findById(saved.getCourseId()).map(CourseEntity::getTitle).orElse(null)
                : null;
        return toSummary(saved, courseTitle, false, null, null);
    }

    @Transactional
    public ChallengeSummaryDto registerForChallenge(Long challengeId, AuthenticatedUserPrincipal student) {
        ensureChallengeArenaEnabled();
        ChallengeEntity ch = challengeRepository.findById(challengeId)
                .orElseThrow(() -> new ResourceNotFoundException("Challenge not found: " + challengeId));
        if (ch.getStatus() != ChallengeStatus.OPEN) {
            throw new IllegalArgumentException("Challenge is not open for registration.");
        }
        if (registrationRepository.findByChallengeIdAndStudentId(challengeId, student.id()).isPresent()) {
            throw new IllegalArgumentException("You are already registered for this challenge.");
        }
        registrationRepository.save(ChallengeRegistrationEntity.builder()
                .challenge(ch)
                .studentId(student.id())
                .build());

        timelineService.recordEvent(
                student.id(),
                LearningEventType.CHALLENGE_SUBMISSION,
                "Registered for Challenge: " + ch.getTitle(),
                ch.getCategory() + " (" + ch.getDifficulty() + ")",
                ch.getCourseId(),
                "CHAL-REG-" + ch.getId(),
                null,
                5
        );
        String courseTitle = ch.getCourseId() != null
                ? courseRepository.findById(ch.getCourseId()).map(CourseEntity::getTitle).orElse(null)
                : null;
        return toSummary(ch, courseTitle, true, null, null);
    }

    @Transactional
    public ChallengeSubmissionDto submitChallengeProject(
            Long challengeId,
            SubmitChallengeRequest req,
            AuthenticatedUserPrincipal student
    ) {
        ensureChallengeArenaEnabled();
        ChallengeEntity ch = challengeRepository.findById(challengeId)
                .orElseThrow(() -> new ResourceNotFoundException("Challenge not found: " + challengeId));
        if (req.githubRepoUrl() == null || !req.githubRepoUrl().trim().toLowerCase(Locale.ROOT).startsWith("http")) {
            throw new IllegalArgumentException("A valid GitHub repository URL (https://...) is required.");
        }
        // Auto-register if open and not yet registered
        if (registrationRepository.findByChallengeIdAndStudentId(challengeId, student.id()).isEmpty()) {
            if (ch.getStatus() != ChallengeStatus.OPEN) {
                throw new IllegalArgumentException("Challenge is closed for new submissions.");
            }
            registrationRepository.save(ChallengeRegistrationEntity.builder()
                    .challenge(ch)
                    .studentId(student.id())
                    .build());
        }

        ChallengeSubmissionEntity sub = submissionRepository.findFirstByChallengeIdAndStudentIdOrderBySubmittedAtDesc(challengeId, student.id())
                .orElseGet(() -> ChallengeSubmissionEntity.builder()
                        .challenge(ch)
                        .studentId(student.id())
                        .build());

        sub.setGithubRepoUrl(req.githubRepoUrl().trim());
        sub.setLiveDemoUrl(req.liveDemoUrl() != null ? req.liveDemoUrl().trim() : null);
        sub.setDocumentationUrl(req.documentationUrl() != null ? req.documentationUrl().trim() : null);
        sub.setDocumentationFileName(req.documentationFileName() != null ? req.documentationFileName().trim() : null);
        sub.setDocumentationStorageKey(req.documentationStorageKey() != null ? req.documentationStorageKey().trim() : null);
        sub.setSummaryNotes(req.summaryNotes() != null ? req.summaryNotes().trim() : null);
        sub.setStatus(ChallengeSubmissionStatus.SUBMITTED);
        ChallengeSubmissionEntity saved = submissionRepository.save(sub);

        timelineService.recordEvent(
                student.id(),
                LearningEventType.CHALLENGE_SUBMISSION,
                "Submitted Project: " + ch.getTitle(),
                "Repo: " + saved.getGithubRepoUrl(),
                ch.getCourseId(),
                "CHAL-SUB-" + saved.getId(),
                null,
                45
        );

        UserEntity studentUser = userRepository.findById(student.id()).orElse(null);
        return toSubmissionDto(saved, studentUser);
    }

    public List<ChallengeSubmissionDto> listSubmissionsForInstructor(Long challengeId, AuthenticatedUserPrincipal actor) {
        List<ChallengeSubmissionEntity> list;
        if (challengeId != null) {
            ChallengeEntity ch = challengeRepository.findById(challengeId)
                    .orElseThrow(() -> new ResourceNotFoundException("Challenge not found"));
            if (actor.role() == Role.TEACHER && !Objects.equals(ch.getCreatedById(), actor.id())) {
                throw new AccessDeniedException("You do not own this challenge.");
            }
            list = submissionRepository.findByChallengeIdOrderBySubmittedAtDesc(challengeId);
        } else if (actor.role() == Role.ADMIN) {
            list = submissionRepository.findAll();
        } else {
            List<Long> myChallengeIds = challengeRepository.findByCreatedByIdOrderByCreatedAtDesc(actor.id())
                    .stream().map(ChallengeEntity::getId).toList();
            list = myChallengeIds.isEmpty() ? List.of() : submissionRepository.findByChallengeIdInOrderBySubmittedAtDesc(myChallengeIds);
        }
        Map<Long, UserEntity> users = userRepository.findAll().stream().collect(Collectors.toMap(UserEntity::getId, u -> u));
        return list.stream().map(s -> toSubmissionDto(s, users.get(s.getStudentId()))).toList();
    }

    @Transactional
    public ChallengeSubmissionDto evaluateSubmission(
            Long submissionId,
            EvaluateChallengeSubmissionRequest req,
            AuthenticatedUserPrincipal actor
    ) {
        ChallengeSubmissionEntity sub = submissionRepository.findById(submissionId)
                .orElseThrow(() -> new ResourceNotFoundException("Challenge submission not found: " + submissionId));
        ChallengeEntity ch = sub.getChallenge();
        if (actor.role() == Role.TEACHER && !Objects.equals(ch.getCreatedById(), actor.id())) {
            throw new AccessDeniedException("Only the challenge creator or an Admin can grade this submission.");
        }
        int maxScore = ch.getMaxScore() != null && ch.getMaxScore() > 0 ? ch.getMaxScore() : 100;
        Integer score = req.score();
        if (score != null && (score < 0 || score > maxScore)) {
            throw new IllegalArgumentException("Score must be between 0 and " + maxScore);
        }
        ChallengeSubmissionStatus nextStatus = req.status() != null
                ? req.status()
                : (score != null ? ChallengeSubmissionStatus.GRADED : ChallengeSubmissionStatus.UNDER_REVIEW);

        sub.setScore(score);
        sub.setStatus(nextStatus);
        sub.setTeacherFeedback(req.teacherFeedback());
        sub.setEvaluatedById(actor.id());
        sub.setEvaluatedAt(LocalDateTime.now());
        ChallengeSubmissionEntity saved = submissionRepository.save(sub);

        if (nextStatus == ChallengeSubmissionStatus.GRADED && score != null) {
            double pct = Math.round((score * 1000.0) / maxScore) / 10.0;
            String primarySkill = parseTags(ch.getSkillTags(), ch.getCategory()).get(0);
            skillSnapshotRepository.save(SkillSnapshotEntity.builder()
                    .studentId(sub.getStudentId())
                    .skillName(primarySkill)
                    .scorePercent(pct)
                    .sourceType("CHALLENGE")
                    .sourceTitle(ch.getTitle())
                    .build());

            timelineService.recordEvent(
                    sub.getStudentId(),
                    LearningEventType.PROJECT_COMPLETION,
                    "Challenge Graded: " + ch.getTitle(),
                    String.format(Locale.US, "Score %d/%d (%.1f%%) — %s", score, maxScore, pct,
                            req.teacherFeedback() != null ? req.teacherFeedback() : "Evaluated"),
                    ch.getCourseId(),
                    "CHAL-EVAL-" + saved.getId(),
                    pct,
                    30
            );
            notificationService.notify(
                    sub.getStudentId(),
                    "Challenge Project Evaluated",
                    String.format("Your project for '%s' received %d/%d.", ch.getTitle(), score, maxScore),
                    NotificationType.RESULT_PUBLISHED,
                    "CHALLENGE_SUBMISSION",
                    saved.getId(),
                    "/student/intelligence?tab=challenges"
            );
        }

        auditLogService.log(actor, "EVALUATE_CHALLENGE_SUBMISSION", "ChallengeSubmission", String.valueOf(saved.getId()),
                "Challenge=" + ch.getTitle() + ", status=" + nextStatus + ", score=" + score);

        UserEntity studentUser = userRepository.findById(sub.getStudentId()).orElse(null);
        return toSubmissionDto(saved, studentUser);
    }

    public List<ChallengeLeaderboardEntry> getLeaderboard() {
        List<ChallengeSubmissionEntity> graded = submissionRepository.findByStatus(ChallengeSubmissionStatus.GRADED);
        Map<Long, UserEntity> users = userRepository.findAll().stream().collect(Collectors.toMap(UserEntity::getId, u -> u));

        Map<Long, List<ChallengeSubmissionEntity>> byStudent = graded.stream()
                .collect(Collectors.groupingBy(ChallengeSubmissionEntity::getStudentId));

        List<ChallengeLeaderboardEntry> rows = new ArrayList<>();
        for (Map.Entry<Long, List<ChallengeSubmissionEntity>> entry : byStudent.entrySet()) {
            Long sid = entry.getKey();
            UserEntity u = users.get(sid);
            if (u == null) continue;
            List<ChallengeSubmissionEntity> subs = entry.getValue();
            int totalScore = subs.stream().mapToInt(s -> s.getScore() != null ? s.getScore() : 0).sum();
            double avgPct = Math.round(subs.stream()
                    .mapToDouble(s -> {
                        int max = s.getChallenge().getMaxScore() != null && s.getChallenge().getMaxScore() > 0
                                ? s.getChallenge().getMaxScore() : 100;
                        return s.getScore() != null ? (s.getScore() * 100.0) / max : 0.0;
                    })
                    .average().orElse(0.0) * 10.0) / 10.0;
            List<String> skills = subs.stream()
                    .flatMap(s -> parseTags(s.getChallenge().getSkillTags(), s.getChallenge().getCategory()).stream())
                    .distinct().limit(4).toList();
            rows.add(new ChallengeLeaderboardEntry(0, sid, u.getFullName(), subs.size(), totalScore, avgPct, skills));
        }

        rows.sort(Comparator.comparingInt(ChallengeLeaderboardEntry::totalScore).reversed()
                .thenComparingDouble(ChallengeLeaderboardEntry::averageScorePercent).reversed());

        List<ChallengeLeaderboardEntry> ranked = new ArrayList<>();
        for (int i = 0; i < rows.size(); i++) {
            ChallengeLeaderboardEntry r = rows.get(i);
            ranked.add(new ChallengeLeaderboardEntry(
                    i + 1, r.studentId(), r.studentName(), r.challengesCompleted(),
                    r.totalScore(), r.averageScorePercent(), r.topSkills()
            ));
        }
        return ranked;
    }

    private ChallengeSummaryDto toSummary(
            ChallengeEntity c,
            String courseTitle,
            boolean registeredByMe,
            ChallengeSubmissionEntity mySub,
            UserEntity student
    ) {
        return new ChallengeSummaryDto(
                c.getId(),
                c.getTitle(),
                c.getSlug(),
                c.getCategory(),
                c.getDifficulty(),
                c.getDescription(),
                c.getInstructions(),
                c.getCourseId(),
                courseTitle,
                parseTags(c.getSkillTags(), c.getCategory()),
                c.getMaxScore(),
                c.getDeadline(),
                c.getStatus(),
                c.getCreatedByName(),
                registrationRepository.countByChallengeId(c.getId()),
                submissionRepository.findByChallengeIdOrderBySubmittedAtDesc(c.getId()).size(),
                registeredByMe,
                mySub != null ? toSubmissionDto(mySub, student) : null
        );
    }

    private ChallengeSubmissionDto toSubmissionDto(ChallengeSubmissionEntity s, UserEntity u) {
        return new ChallengeSubmissionDto(
                s.getId(),
                s.getChallenge().getId(),
                s.getChallenge().getTitle(),
                s.getStudentId(),
                u != null ? u.getFullName() : "Student #" + s.getStudentId(),
                u != null ? u.getEmail() : "",
                s.getGithubRepoUrl(),
                s.getLiveDemoUrl(),
                s.getDocumentationUrl(),
                s.getDocumentationFileName(),
                s.getSummaryNotes(),
                s.getStatus(),
                s.getScore(),
                s.getChallenge().getMaxScore(),
                s.getTeacherFeedback(),
                s.getSubmittedAt(),
                s.getEvaluatedAt()
        );
    }

    private void ensureChallengeArenaEnabled() {
        AiFeatureConfigEntity cfg = governanceService.getOrCreateAiConfig();
        if (!Boolean.TRUE.equals(cfg.getChallengeArenaEnabled())) {
            throw new AccessDeniedException("Challenge Arena has been disabled by Administrator.");
        }
    }

    private List<String> parseTags(String csv, String fallback) {
        if (csv != null && !csv.isBlank()) {
            List<String> list = Arrays.stream(csv.split(",")).map(String::trim).filter(s -> !s.isBlank()).toList();
            if (!list.isEmpty()) return list;
        }
        return List.of(fallback != null && !fallback.isBlank() ? fallback : "Engineering");
    }
}
