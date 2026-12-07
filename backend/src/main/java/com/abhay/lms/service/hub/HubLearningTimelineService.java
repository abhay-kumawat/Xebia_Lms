package com.abhay.lms.service.hub;

import com.abhay.lms.dto.hub.HubDtos.LearningEventDto;
import com.abhay.lms.dto.hub.HubDtos.StreakStatsDto;
import com.abhay.lms.dto.hub.HubDtos.TimelineComparisonBucket;
import com.abhay.lms.entity.auth.UserEntity;
import com.abhay.lms.entity.hub.*;
import com.abhay.lms.entity.learning.*;
import com.abhay.lms.repository.*;
import com.abhay.lms.repository.hub.ChallengeSubmissionRepository;
import com.abhay.lms.repository.hub.LearningEventRepository;
import com.abhay.lms.repository.hub.LearningProfileRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.*;

@Service
public class HubLearningTimelineService {

    private final LearningProfileRepository profileRepository;
    private final LearningEventRepository eventRepository;
    private final CourseEnrollmentRepository enrollmentRepository;
    private final CourseRepository courseRepository;
    private final LessonProgressRepository lessonProgressRepository;
    private final CourseLessonRepository lessonRepository;
    private final QuizAttemptRepository attemptRepository;
    private final QuizResultRepository resultRepository;
    private final QuizRepository quizRepository;
    private final SubmissionRepository submissionRepository;
    private final IssuedCertificateRepository certificateRepository;
    private final ChallengeSubmissionRepository challengeSubmissionRepository;

    public HubLearningTimelineService(
            LearningProfileRepository profileRepository,
            LearningEventRepository eventRepository,
            CourseEnrollmentRepository enrollmentRepository,
            CourseRepository courseRepository,
            LessonProgressRepository lessonProgressRepository,
            CourseLessonRepository lessonRepository,
            QuizAttemptRepository attemptRepository,
            QuizResultRepository resultRepository,
            QuizRepository quizRepository,
            SubmissionRepository submissionRepository,
            IssuedCertificateRepository certificateRepository,
            ChallengeSubmissionRepository challengeSubmissionRepository
    ) {
        this.profileRepository = profileRepository;
        this.eventRepository = eventRepository;
        this.enrollmentRepository = enrollmentRepository;
        this.courseRepository = courseRepository;
        this.lessonProgressRepository = lessonProgressRepository;
        this.lessonRepository = lessonRepository;
        this.attemptRepository = attemptRepository;
        this.resultRepository = resultRepository;
        this.quizRepository = quizRepository;
        this.submissionRepository = submissionRepository;
        this.certificateRepository = certificateRepository;
        this.challengeSubmissionRepository = challengeSubmissionRepository;
    }

    @Transactional
    public void recordEvent(
            Long studentId,
            LearningEventType type,
            String title,
            String description,
            Long courseId,
            String referenceId,
            Double scoreOrProgress,
            Integer minutesSpent
    ) {
        if (studentId == null) return;
        LearningEventEntity ev = LearningEventEntity.builder()
                .studentId(studentId)
                .eventType(type)
                .title(title)
                .description(description)
                .courseId(courseId)
                .referenceId(referenceId)
                .scoreOrProgress(scoreOrProgress)
                .minutesSpent(minutesSpent != null ? minutesSpent : 0)
                .occurredAt(LocalDateTime.now())
                .build();
        eventRepository.save(ev);
        touchProfileActivity(studentId, LocalDate.now(), minutesSpent != null ? minutesSpent : 0);
    }

    @Transactional
    public LearningProfileEntity getOrCreateProfile(Long studentId) {
        return profileRepository.findByStudentId(studentId).orElseGet(() ->
                profileRepository.save(LearningProfileEntity.builder()
                        .studentId(studentId)
                        .currentStreakDays(0)
                        .longestStreakDays(0)
                        .weeklyGoalMinutes(180)
                        .totalStudyMinutes(0L)
                        .preferredAiMode(AiAssistantMode.DOUBT)
                        .build()));
    }

    @Transactional
    public void touchProfileActivity(Long studentId, LocalDate activeDay, int deltaMinutes) {
        LearningProfileEntity profile = getOrCreateProfile(studentId);
        LocalDate prev = profile.getLastActiveDate();
        if (prev == null) {
            profile.setCurrentStreakDays(1);
            profile.setLongestStreakDays(Math.max(1, profile.getLongestStreakDays()));
            profile.setLastActiveDate(activeDay);
        } else if (activeDay.isAfter(prev)) {
            long gap = ChronoUnit.DAYS.between(prev, activeDay);
            int nextStreak = gap == 1 ? profile.getCurrentStreakDays() + 1 : 1;
            profile.setCurrentStreakDays(nextStreak);
            profile.setLongestStreakDays(Math.max(profile.getLongestStreakDays(), nextStreak));
            profile.setLastActiveDate(activeDay);
        }
        profile.setTotalStudyMinutes((profile.getTotalStudyMinutes() != null ? profile.getTotalStudyMinutes() : 0L) + Math.max(0, deltaMinutes));
        profileRepository.save(profile);
    }

    @Transactional
    public List<LearningEventDto> getChronologicalTimeline(UserEntity student, LearningEventType filterType) {
        Long studentId = student.getId();
        Map<String, LearningEventDto> merged = new LinkedHashMap<>();

        // 1. Explicitly persisted hub learning events
        List<LearningEventEntity> stored = eventRepository.findByStudentIdOrderByOccurredAtDesc(studentId);
        for (LearningEventEntity e : stored) {
            String key = "EV:" + e.getId();
            merged.put(key, new LearningEventDto(
                    e.getId(),
                    e.getEventType(),
                    e.getTitle(),
                    e.getDescription(),
                    e.getCourseId(),
                    e.getReferenceId(),
                    e.getScoreOrProgress(),
                    e.getMinutesSpent(),
                    e.getOccurredAt()
            ));
        }

        // 2. Real LMS history derived directly from core tables (avoid duplicates cleanly via deterministic keys)
        Map<Long, CourseEntity> courses = new HashMap<>();
        courseRepository.findAll().forEach(c -> courses.put(c.getId(), c));
        Map<Long, CourseLessonEntity> lessons = new HashMap<>();
        lessonRepository.findAll().forEach(l -> lessons.put(l.getId(), l));
        Map<Long, QuizEntity> quizzes = new HashMap<>();
        quizRepository.findAll().forEach(q -> quizzes.put(q.getId(), q));
        Map<Long, QuizResultEntity> resultByAttempt = new HashMap<>();
        resultRepository.findByStudentIdAndResultStatus(studentId, ResultStatus.PUBLISHED)
                .forEach(r -> resultByAttempt.put(r.getAttemptId(), r));

        for (CourseEnrollmentEntity en : enrollmentRepository.findByStudentIdOrderByUpdatedAtDesc(studentId)) {
            CourseEntity c = courses.get(en.getCourseId());
            String title = c != null ? c.getTitle() : "Course #" + en.getCourseId();
            merged.put("ENROLL:" + en.getId(), new LearningEventDto(
                    100_000L + en.getId(),
                    LearningEventType.COURSE_ENROLLMENT,
                    "Enrolled in " + title,
                    "Enrollment status: " + en.getEnrollmentStatus().name(),
                    en.getCourseId(),
                    "ENROLL-" + en.getId(),
                    null,
                    0,
                    en.getEnrolledAt()
            ));
        }

        for (LessonProgressEntity lp : lessonProgressRepository.findByStudentId(studentId)) {
            CourseLessonEntity lesson = lessons.get(lp.getLessonId());
            String title = lesson != null ? lesson.getTitle() : "Lesson #" + lp.getLessonId();
            LocalDateTime ts = lp.getCompletedAt() != null ? lp.getCompletedAt() : lp.getLastAccessedAt();
            if (ts == null) ts = lp.getUpdatedAt();
            int mins = lp.getTimeSpentSeconds() != null ? (int) Math.round(lp.getTimeSpentSeconds() / 60.0) : 0;
            if (Boolean.TRUE.equals(lp.getCompleted()) && ts != null) {
                merged.put("LESSON:" + lp.getId(), new LearningEventDto(
                        200_000L + lp.getId(),
                        LearningEventType.LESSON_COMPLETION,
                        "Completed lesson: " + title,
                        "Time invested: " + mins + " min",
                        lp.getCourseId(),
                        "LESSON-" + lp.getLessonId(),
                        100.0,
                        mins,
                        ts
                ));
            }
        }

        for (QuizAttemptEntity a : attemptRepository.findByStudentIdOrderByStartedAtDesc(studentId)) {
            QuizEntity q = quizzes.get(a.getQuizId());
            QuizResultEntity r = resultByAttempt.get(a.getId());
            LocalDateTime ts = a.getSubmittedAt() != null ? a.getSubmittedAt() : a.getStartedAt();
            Double pct = r != null ? r.getPercentage() : null;
            merged.put("QUIZ:" + a.getId(), new LearningEventDto(
                    300_000L + a.getId(),
                    LearningEventType.QUIZ_ATTEMPT,
                    (q != null ? q.getTitle() : "Quiz #" + a.getQuizId()),
                    r != null
                            ? String.format(Locale.US, "Published score %.1f%% (%s)", r.getPercentage(), Boolean.TRUE.equals(r.getPassed()) ? "Passed" : "Needs Review")
                            : "Attempt status: " + a.getStatus().name(),
                    q != null ? q.getCourseId() : null,
                    "ATTEMPT-" + a.getId(),
                    pct,
                    15,
                    ts
            ));
        }

        if (student.getEmail() != null) {
            for (SubmissionEntity sub : submissionRepository.findByEmailIgnoreCaseOrderByCreatedAtDesc(student.getEmail())) {
                LocalDateTime ts = sub.getUpdatedAt() != null ? sub.getUpdatedAt() : sub.getCreatedAt();
                merged.put("SUB:" + sub.getId(), new LearningEventDto(
                        400_000L + sub.getId(),
                        LearningEventType.ASSIGNMENT_SUBMISSION,
                        "Assignment: " + sub.getAssessmentTitle(),
                        "Status: " + sub.getStatus() + (sub.getScore() != null ? " (Score " + sub.getScore() + ")" : ""),
                        null,
                        "SUB-" + sub.getId(),
                        sub.getScore() != null ? sub.getScore().doubleValue() : null,
                        20,
                        ts
                ));
            }
        }

        for (IssuedCertificateEntity cert : certificateRepository.findByStudentIdOrderByIssuedAtDesc(studentId)) {
            if (cert.getStatus() == CertificateStatus.VALID) {
                merged.put("CERT:" + cert.getId(), new LearningEventDto(
                        500_000L + cert.getId(),
                        LearningEventType.CERTIFICATE_ISSUED,
                        "Earned Certificate: " + cert.getAssessmentName(),
                        "Credential ID: " + cert.getCertificateId(),
                        cert.getCourseId(),
                        cert.getCertificateId(),
                        cert.getFinalPercentage(),
                        0,
                        cert.getIssuedAt()
                ));
            }
        }

        for (ChallengeSubmissionEntity cs : challengeSubmissionRepository.findByStudentIdOrderBySubmittedAtDesc(studentId)) {
            if (cs.getStatus() == ChallengeSubmissionStatus.GRADED && cs.getEvaluatedAt() != null) {
                double maxScore = cs.getChallenge().getMaxScore() != null && cs.getChallenge().getMaxScore() > 0
                        ? cs.getChallenge().getMaxScore() : 100.0;
                double pct = cs.getScore() != null ? Math.round((cs.getScore() * 1000.0) / maxScore) / 10.0 : 0.0;
                merged.put("CHALGRADED:" + cs.getId(), new LearningEventDto(
                        600_000L + cs.getId(),
                        LearningEventType.PROJECT_COMPLETION,
                        "Project Graded: " + cs.getChallenge().getTitle(),
                        String.format(Locale.US, "Score: %d/%d", cs.getScore() != null ? cs.getScore() : 0, cs.getChallenge().getMaxScore()),
                        cs.getChallenge().getCourseId(),
                        "CHAL-" + cs.getChallenge().getId(),
                        pct,
                        45,
                        cs.getEvaluatedAt()
                ));
            }
        }

        List<LearningEventDto> result = merged.values().stream()
                .filter(e -> e.occurredAt() != null)
                .filter(e -> filterType == null || e.eventType() == filterType)
                .sorted(Comparator.comparing(LearningEventDto::occurredAt).reversed())
                .toList();

        // Sync streak accurately from real active days across all events
        syncStreakFromEvents(studentId, result);
        return result;
    }

    @Transactional
    protected void syncStreakFromEvents(Long studentId, List<LearningEventDto> events) {
        TreeSet<LocalDate> activeDays = new TreeSet<>();
        for (LearningEventDto e : events) {
            if (e.occurredAt() != null) {
                activeDays.add(e.occurredAt().toLocalDate());
            }
        }
        LearningProfileEntity profile = getOrCreateProfile(studentId);
        if (activeDays.isEmpty()) {
            return;
        }
        // Compute longest consecutive streak + current trailing streak
        int longest = 0;
        int run = 0;
        LocalDate prev = null;
        for (LocalDate d : activeDays) {
            if (prev != null && ChronoUnit.DAYS.between(prev, d) == 1) {
                run++;
            } else {
                run = 1;
            }
            longest = Math.max(longest, run);
            prev = d;
        }
        LocalDate latest = activeDays.last();
        int current = 0;
        LocalDate today = LocalDate.now();
        if (!latest.isBefore(today.minusDays(1))) {
            LocalDate cursor = latest;
            while (activeDays.contains(cursor)) {
                current++;
                cursor = cursor.minusDays(1);
            }
        }
        long totalMinutes = lessonProgressRepository.findByStudentId(studentId).stream()
                .mapToLong(lp -> lp.getTimeSpentSeconds() != null ? lp.getTimeSpentSeconds() : 0L)
                .sum() / 60L;

        profile.setCurrentStreakDays(current);
        profile.setLongestStreakDays(Math.max(longest, profile.getLongestStreakDays()));
        profile.setLastActiveDate(latest);
        profile.setTotalStudyMinutes(Math.max(totalMinutes, profile.getTotalStudyMinutes() != null ? profile.getTotalStudyMinutes() : 0L));
        profileRepository.save(profile);
    }

    public StreakStatsDto buildStreakStats(Long studentId, List<LearningEventDto> events) {
        LearningProfileEntity p = getOrCreateProfile(studentId);
        LocalDateTime weekStart = LocalDate.now().minusDays(7).atStartOfDay();
        LocalDateTime monthStart = LocalDate.now().minusDays(30).atStartOfDay();
        long minsWeek = events.stream()
                .filter(e -> !e.occurredAt().isBefore(weekStart))
                .mapToLong(e -> e.minutesSpent() != null ? e.minutesSpent() : 0)
                .sum();
        long minsMonth = events.stream()
                .filter(e -> !e.occurredAt().isBefore(monthStart))
                .mapToLong(e -> e.minutesSpent() != null ? e.minutesSpent() : 0)
                .sum();
        return new StreakStatsDto(
                p.getCurrentStreakDays() != null ? p.getCurrentStreakDays() : 0,
                p.getLongestStreakDays() != null ? p.getLongestStreakDays() : 0,
                p.getLastActiveDate(),
                p.getWeeklyGoalMinutes() != null ? p.getWeeklyGoalMinutes() : 180,
                minsWeek,
                minsMonth
        );
    }

    public List<TimelineComparisonBucket> buildWeeklyComparison(List<LearningEventDto> events) {
        LocalDateTime now = LocalDateTime.now();
        return List.of(
                summarizeWindow("Previous 7 Days", events, now.minusDays(14), now.minusDays(7)),
                summarizeWindow("Last 7 Days", events, now.minusDays(7), now.plusMinutes(1))
        );
    }

    public List<TimelineComparisonBucket> buildMonthlyComparison(List<LearningEventDto> events) {
        LocalDateTime now = LocalDateTime.now();
        return List.of(
                summarizeWindow("Previous 30 Days", events, now.minusDays(60), now.minusDays(30)),
                summarizeWindow("Last 30 Days", events, now.minusDays(30), now.plusMinutes(1))
        );
    }

    private TimelineComparisonBucket summarizeWindow(
            String label,
            List<LearningEventDto> events,
            LocalDateTime start,
            LocalDateTime end
    ) {
        long minutes = 0;
        int lessons = 0;
        int quizzes = 0;
        int assignments = 0;
        int challenges = 0;
        int count = 0;
        for (LearningEventDto e : events) {
            if (!e.occurredAt().isBefore(start) && e.occurredAt().isBefore(end)) {
                count++;
                minutes += e.minutesSpent() != null ? e.minutesSpent() : 0;
                if (e.eventType() == LearningEventType.LESSON_COMPLETION) lessons++;
                if (e.eventType() == LearningEventType.QUIZ_ATTEMPT) quizzes++;
                if (e.eventType() == LearningEventType.ASSIGNMENT_SUBMISSION) assignments++;
                if (e.eventType() == LearningEventType.CHALLENGE_SUBMISSION || e.eventType() == LearningEventType.PROJECT_COMPLETION) challenges++;
            }
        }
        return new TimelineComparisonBucket(label, minutes, lessons, quizzes, assignments, challenges, count);
    }
}
