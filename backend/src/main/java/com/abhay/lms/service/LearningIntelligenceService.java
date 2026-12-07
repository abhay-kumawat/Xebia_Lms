package com.abhay.lms.service;

import com.abhay.lms.dto.intelligence.IntelligenceDtos.*;
import com.abhay.lms.entity.auth.Role;
import com.abhay.lms.entity.auth.UserEntity;
import com.abhay.lms.entity.learning.*;
import com.abhay.lms.exception.ResourceNotFoundException;
import com.abhay.lms.repository.*;
import com.abhay.lms.security.AuthenticatedUserPrincipal;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class LearningIntelligenceService {

    private static final DateTimeFormatter SHORT_DATE = DateTimeFormatter.ofPattern("MMM dd");

    private final UserRepository userRepository;
    private final CourseRepository courseRepository;
    private final CourseLessonRepository lessonRepository;
    private final CourseAssessmentLinkRepository assessmentLinkRepository;
    private final CourseEnrollmentRepository enrollmentRepository;
    private final CourseProgressRepository courseProgressRepository;
    private final LessonProgressRepository lessonProgressRepository;
    private final QuizRepository quizRepository;
    private final QuizAttemptRepository attemptRepository;
    private final QuizResultRepository resultRepository;
    private final QuizAssignmentStudentRepository assignmentStudentRepository;
    private final IssuedCertificateRepository certificateRepository;
    private final SkillPassportPdfRenderer passportPdfRenderer;

    public LearningIntelligenceService(
            UserRepository userRepository,
            CourseRepository courseRepository,
            CourseLessonRepository lessonRepository,
            CourseAssessmentLinkRepository assessmentLinkRepository,
            CourseEnrollmentRepository enrollmentRepository,
            CourseProgressRepository courseProgressRepository,
            LessonProgressRepository lessonProgressRepository,
            QuizRepository quizRepository,
            QuizAttemptRepository attemptRepository,
            QuizResultRepository resultRepository,
            QuizAssignmentStudentRepository assignmentStudentRepository,
            IssuedCertificateRepository certificateRepository,
            SkillPassportPdfRenderer passportPdfRenderer
    ) {
        this.userRepository = userRepository;
        this.courseRepository = courseRepository;
        this.lessonRepository = lessonRepository;
        this.assessmentLinkRepository = assessmentLinkRepository;
        this.enrollmentRepository = enrollmentRepository;
        this.courseProgressRepository = courseProgressRepository;
        this.lessonProgressRepository = lessonProgressRepository;
        this.quizRepository = quizRepository;
        this.attemptRepository = attemptRepository;
        this.resultRepository = resultRepository;
        this.assignmentStudentRepository = assignmentStudentRepository;
        this.certificateRepository = certificateRepository;
        this.passportPdfRenderer = passportPdfRenderer;
    }

    public List<ExplainableMetricRule> getExplainableRules() {
        return List.of(
                new ExplainableMetricRule(
                        "Topic Strength Score",
                        "When both quizzes and course lessons exist: 70% Published Quiz Average + 30% Course Progress. Strong >= 75%, Developing 55%-74%, Weak < 55%."
                ),
                new ExplainableMetricRule(
                        "Academic Support Indicator",
                        "HIGH if Published Quiz Avg < 55%, >= 2 failed quizzes, or >= 7 days enrolled with < 20% progress. MEDIUM if Quiz Avg 55%-69% or Progress < 45%."
                ),
                new ExplainableMetricRule(
                        "Skill Proficiency Level",
                        "Verified Master >= 85% with valid certificate; Proficient >= 75%; Intermediate >= 55%; Foundational < 55% or active enrollment."
                ),
                new ExplainableMetricRule(
                        "Personalized Learning Path",
                        "Prioritizes next uncompleted lesson in active courses, revision lessons for topics < 70%, and unattempted or failed course quizzes."
                )
        );
    }

    // ── Feature 1 & 4: Student Learning Intelligence & Personalized Path ──────

    public StudentLearningIntelligenceResponse getStudentIntelligence(Long studentId, AuthenticatedUserPrincipal actor) {
        enforceStudentReportAccess(studentId, actor);
        UserEntity student = userRepository.findById(studentId)
                .orElseThrow(() -> new ResourceNotFoundException("Student not found: " + studentId));

        List<CourseEnrollmentEntity> enrollments = enrollmentRepository.findByStudentIdAndEnrollmentStatusIn(
                studentId, List.of(EnrollmentStatus.ENROLLED, EnrollmentStatus.COMPLETED));
        List<Long> enrolledCourseIds = enrollments.stream().map(CourseEnrollmentEntity::getCourseId).distinct().toList();
        Map<Long, CourseEntity> allCourseMap = courseRepository.findAllWithCategory().stream()
                .collect(Collectors.toMap(CourseEntity::getId, c -> c));

        Map<Long, CourseProgressEntity> progressByCourse = courseProgressRepository.findByStudentId(studentId).stream()
                .collect(Collectors.toMap(CourseProgressEntity::getCourseId, p -> p, (a, b) -> a));

        List<LessonProgressEntity> lessonProgressList = lessonProgressRepository.findByStudentId(studentId);
        long totalSecondsSpent = lessonProgressList.stream()
                .mapToLong(lp -> lp.getTimeSpentSeconds() != null ? lp.getTimeSpentSeconds() : 0L)
                .sum();
        long totalLearningMinutes = Math.round(totalSecondsSpent / 60.0);

        List<QuizResultEntity> publishedResults = resultRepository.findByStudentIdAndResultStatus(studentId, ResultStatus.PUBLISHED);
        List<QuizAttemptEntity> allAttempts = attemptRepository.findByStudentIdOrderByStartedAtDesc(studentId);
        Map<Long, QuizEntity> quizMap = quizRepository.findAll().stream()
                .collect(Collectors.toMap(QuizEntity::getId, q -> q));

        List<IssuedCertificateEntity> validCerts = certificateRepository.findByStudentIdOrderByIssuedAtDesc(studentId).stream()
                .filter(c -> c.getStatus() == CertificateStatus.VALID)
                .toList();

        // Group quiz performance by courseId (or standalone quiz topic)
        Map<Long, List<QuizResultEntity>> resultsByCourse = new LinkedHashMap<>();
        List<QuizResultEntity> standaloneResults = new ArrayList<>();
        for (QuizResultEntity r : publishedResults) {
            QuizEntity q = quizMap.get(r.getQuizId());
            if (q != null && q.getCourseId() != null && allCourseMap.containsKey(q.getCourseId())) {
                resultsByCourse.computeIfAbsent(q.getCourseId(), k -> new ArrayList<>()).add(r);
            } else {
                standaloneResults.add(r);
            }
        }

        Set<Long> topicCourseIds = new LinkedHashSet<>(enrolledCourseIds);
        topicCourseIds.addAll(resultsByCourse.keySet());

        List<TopicPerformanceDto> allTopics = new ArrayList<>();
        for (Long cid : topicCourseIds) {
            CourseEntity course = allCourseMap.get(cid);
            if (course == null) continue;
            CourseProgressEntity cp = progressByCourse.get(cid);
            List<QuizResultEntity> courseResults = resultsByCourse.getOrDefault(cid, List.of());

            double progressPct = cp != null && cp.getProgressPercent() != null ? cp.getProgressPercent() : 0.0;
            int lessonsDone = cp != null && cp.getCompletedLessonsCount() != null ? cp.getCompletedLessonsCount() : 0;
            int totalLessons = cp != null && cp.getTotalLessonsCount() != null
                    ? cp.getTotalLessonsCount()
                    : (int) lessonRepository.countByCourseIdAndIsActiveTrue(cid);

            double quizAvg = courseResults.isEmpty() ? 0.0
                    : courseResults.stream().mapToDouble(QuizResultEntity::getPercentage).average().orElse(0.0);
            int passedCount = (int) courseResults.stream().filter(r -> Boolean.TRUE.equals(r.getPassed())).count();

            double composite;
            String explanation;
            if (!courseResults.isEmpty() && totalLessons > 0) {
                composite = 0.70 * quizAvg + 0.30 * progressPct;
                explanation = String.format(Locale.US, "70%% quiz avg (%.1f%%) + 30%% course progress (%.1f%%)", quizAvg, progressPct);
            } else if (!courseResults.isEmpty()) {
                composite = quizAvg;
                explanation = String.format(Locale.US, "Published quiz average across %d attempt(s)", courseResults.size());
            } else {
                composite = progressPct;
                explanation = String.format(Locale.US, "Course lesson completion (%d/%d lessons)", lessonsDone, totalLessons);
            }

            composite = round1(composite);
            String strength = classifyStrength(composite);
            String categoryName = course.getCategory() != null ? course.getCategory().getName() : course.getTitle();

            allTopics.add(new TopicPerformanceDto(
                    categoryName,
                    course.getId(),
                    course.getTitle(),
                    composite,
                    round1(quizAvg),
                    round1(progressPct),
                    courseResults.size(),
                    passedCount,
                    lessonsDone,
                    totalLessons,
                    strength,
                    explanation
            ));
        }

        // Include standalone quizzes (not attached to a CourseEntity) as topics too
        Map<String, List<QuizResultEntity>> standaloneByCategory = new LinkedHashMap<>();
        for (QuizResultEntity r : standaloneResults) {
            QuizEntity q = quizMap.get(r.getQuizId());
            String label = (q != null && q.getCourse() != null && !q.getCourse().isBlank())
                    ? q.getCourse()
                    : (q != null ? q.getTitle() : "Assessment #" + r.getQuizId());
            standaloneByCategory.computeIfAbsent(label, k -> new ArrayList<>()).add(r);
        }
        standaloneByCategory.forEach((label, list) -> {
            double avg = round1(list.stream().mapToDouble(QuizResultEntity::getPercentage).average().orElse(0.0));
            int passed = (int) list.stream().filter(r -> Boolean.TRUE.equals(r.getPassed())).count();
            allTopics.add(new TopicPerformanceDto(
                    label,
                    null,
                    label,
                    avg,
                    avg,
                    0.0,
                    list.size(),
                    passed,
                    0,
                    0,
                    classifyStrength(avg),
                    String.format(Locale.US, "Based on %d published assessment(s)", list.size())
            ));
        });

        allTopics.sort(Comparator.comparingDouble(TopicPerformanceDto::scorePercent).reversed());
        List<TopicPerformanceDto> strongTopics = allTopics.stream().filter(t -> "STRONG".equals(t.strengthLabel())).toList();
        List<TopicPerformanceDto> weakTopics = allTopics.stream()
                .filter(t -> "WEAK".equals(t.strengthLabel()) || "DEVELOPING".equals(t.strengthLabel()))
                .sorted(Comparator.comparingDouble(TopicPerformanceDto::scorePercent))
                .toList();

        double avgQuiz = publishedResults.isEmpty() ? 0.0
                : round1(publishedResults.stream().mapToDouble(QuizResultEntity::getPercentage).average().orElse(0.0));
        double avgProgress = enrollments.isEmpty() ? 0.0
                : round1(enrollments.stream()
                        .mapToDouble(e -> {
                            CourseProgressEntity cp = progressByCourse.get(e.getCourseId());
                            return cp != null && cp.getProgressPercent() != null ? cp.getProgressPercent() : 0.0;
                        })
                        .average().orElse(0.0));

        int completedCourses = (int) enrollments.stream()
                .filter(e -> {
                    CourseProgressEntity cp = progressByCourse.get(e.getCourseId());
                    return e.getEnrollmentStatus() == EnrollmentStatus.COMPLETED
                            || (cp != null && Boolean.TRUE.equals(cp.getCompleted()));
                })
                .count();
        int passedQuizzes = (int) publishedResults.stream().filter(r -> Boolean.TRUE.equals(r.getPassed())).count();

        double overallReadiness;
        if (!publishedResults.isEmpty() && !enrollments.isEmpty()) {
            overallReadiness = round1(0.60 * avgQuiz + 0.40 * avgProgress);
        } else if (!publishedResults.isEmpty()) {
            overallReadiness = avgQuiz;
        } else {
            overallReadiness = avgProgress;
        }

        LocalDateTime lastActivity = computeLastActivity(lessonProgressList, allAttempts, enrollments);
        AcademicSupportIndicator supportIndicator = evaluateAcademicSupport(
                enrollments, progressByCourse, publishedResults, totalLearningMinutes, lastActivity, overallReadiness, avgQuiz, avgProgress);

        List<LearningRecommendationDto> personalizedPath = buildPersonalizedPath(
                studentId, enrollments, allCourseMap, progressByCourse, lessonProgressList, publishedResults, quizMap);

        List<LearningTimelinePoint> timeline = buildProgressTimeline(publishedResults, lessonProgressList, enrollments, progressByCourse, quizMap, allCourseMap);

        return new StudentLearningIntelligenceResponse(
                student.getId(),
                student.getFullName(),
                student.getEmail(),
                overallReadiness,
                avgQuiz,
                avgProgress,
                totalLearningMinutes,
                enrollments.size(),
                completedCourses,
                publishedResults.size(),
                passedQuizzes,
                validCerts.size(),
                supportIndicator,
                strongTopics,
                weakTopics,
                allTopics,
                personalizedPath,
                timeline,
                getExplainableRules()
        );
    }

    // ── Feature 2: Smart Skill Passport & PDF Portfolio ───────────────────────

    public StudentSkillPassportResponse getSkillPassport(Long studentId, AuthenticatedUserPrincipal actor) {
        enforceStudentReportAccess(studentId, actor);
        StudentLearningIntelligenceResponse intel = getStudentIntelligence(studentId, actor);

        List<IssuedCertificateEntity> certs = certificateRepository.findByStudentIdOrderByIssuedAtDesc(studentId);
        Set<Long> certifiedCourseIds = new HashSet<>();
        Set<String> certifiedCourseNames = new HashSet<>();
        List<VerifiedCredentialDto> credentials = new ArrayList<>();

        for (IssuedCertificateEntity c : certs) {
            if (c.getCourseId() != null && c.getStatus() == CertificateStatus.VALID) {
                certifiedCourseIds.add(c.getCourseId());
            }
            if (c.getCourseName() != null && c.getStatus() == CertificateStatus.VALID) {
                certifiedCourseNames.add(c.getCourseName().toLowerCase(Locale.ROOT));
            }
            credentials.add(new VerifiedCredentialDto(
                    c.getCertificateId(),
                    c.getCertificateType() != null ? c.getCertificateType() : "QUIZ",
                    c.getAssessmentName(),
                    c.getCourseName(),
                    c.getTeacherName(),
                    c.getFinalScoreDisplay(),
                    c.getStatus(),
                    c.getIssuedAt(),
                    "/verify-certificate/" + c.getCertificateId()
            ));
        }

        // Build per-skill proficiency rows grouped by course/topic
        List<SkillEntryDto> skills = new ArrayList<>();
        for (TopicPerformanceDto topic : intel.allTopics()) {
            boolean hasCert = (topic.courseId() != null && certifiedCourseIds.contains(topic.courseId()))
                    || (topic.courseTitle() != null && certifiedCourseNames.contains(topic.courseTitle().toLowerCase(Locale.ROOT)));

            String proficiency;
            if (topic.scorePercent() >= 85.0 && hasCert) {
                proficiency = "VERIFIED_MASTER";
            } else if (topic.scorePercent() >= 75.0) {
                proficiency = "PROFICIENT";
            } else if (topic.scorePercent() >= 55.0) {
                proficiency = "INTERMEDIATE";
            } else {
                proficiency = "FOUNDATIONAL";
            }

            String evidence = topic.lessonsCompleted() > 0 && topic.quizzesPassedCount() > 0
                    ? String.format("%d/%d lessons · %d passed assessment(s)%s",
                    topic.lessonsCompleted(), topic.totalLessons(), topic.quizzesPassedCount(), hasCert ? " · Certified" : "")
                    : (topic.quizzesPassedCount() > 0
                    ? String.format("%d passed assessment(s)%s", topic.quizzesPassedCount(), hasCert ? " · Certified" : "")
                    : String.format("%d/%d lessons completed%s", topic.lessonsCompleted(), topic.totalLessons(), hasCert ? " · Certified" : ""));

            skills.add(new SkillEntryDto(
                    topic.courseTitle(),
                    topic.topicName(),
                    proficiency,
                    topic.scorePercent(),
                    topic.courseId() != null ? 1 : 0,
                    topic.quizzesPassedCount(),
                    hasCert,
                    evidence
            ));
        }

        int masterCount = (int) skills.stream()
                .filter(s -> "VERIFIED_MASTER".equals(s.proficiencyLevel()) || "PROFICIENT".equals(s.proficiencyLevel()))
                .count();

        String headline = intel.verifiedCertificatesCount() > 0
                ? String.format("Certified Learner · %d Verified Credential(s)", intel.verifiedCertificatesCount())
                : (intel.enrolledCoursesCount() > 0 ? "Active Xebia Academy Learner" : "New Learner Profile");

        return new StudentSkillPassportResponse(
                intel.studentId(),
                intel.studentName(),
                intel.studentEmail(),
                headline,
                intel.overallReadinessScore(),
                skills.size(),
                masterCount,
                intel.completedCoursesCount(),
                intel.passedQuizzesCount(),
                intel.verifiedCertificatesCount(),
                intel.totalLearningMinutes(),
                LocalDateTime.now(),
                skills,
                credentials
        );
    }

    public byte[] generateSkillPassportPdf(Long studentId, AuthenticatedUserPrincipal actor) {
        StudentSkillPassportResponse passport = getSkillPassport(studentId, actor);
        return passportPdfRenderer.renderSkillPassportPdf(passport);
    }

    // ── Feature 3 & Admin: Teacher / Platform Intelligence Dashboard ──────────

    public TeacherIntelligenceDashboardResponse getInstructorOrAdminIntelligence(
            AuthenticatedUserPrincipal actor, boolean platformWide) {
        boolean isPlatformWide = platformWide || actor.role() == Role.ADMIN;

        List<CourseEntity> scopedCourses = isPlatformWide
                ? courseRepository.findAllWithCategory()
                : courseRepository.findByCreatorIdOrderByUpdatedAtDesc(actor.id());
        Set<Long> scopedCourseIds = scopedCourses.stream().map(CourseEntity::getId).collect(Collectors.toSet());
        Map<Long, CourseEntity> courseMap = scopedCourses.stream().collect(Collectors.toMap(CourseEntity::getId, c -> c));

        List<QuizEntity> scopedQuizzes = isPlatformWide
                ? quizRepository.findAll()
                : quizRepository.findByTeacherIdOrTeacherIdIsNullOrderByCreatedAtDesc(actor.id());
        Set<Long> scopedQuizIds = scopedQuizzes.stream().map(QuizEntity::getId).collect(Collectors.toSet());
        Map<Long, QuizEntity> quizMap = scopedQuizzes.stream().collect(Collectors.toMap(QuizEntity::getId, q -> q));

        // Discover all students interacting with scoped courses or quizzes
        Set<Long> studentIds = new LinkedHashSet<>();
        for (Long cid : scopedCourseIds) {
            enrollmentRepository.findByCourseIdAndEnrollmentStatusIn(
                    cid, List.of(EnrollmentStatus.ENROLLED, EnrollmentStatus.COMPLETED))
                    .forEach(e -> studentIds.add(e.getStudentId()));
        }
        if (!scopedQuizIds.isEmpty()) {
            attemptRepository.findByQuizIdInOrderByStartedAtDesc(scopedQuizIds)
                    .forEach(a -> studentIds.add(a.getStudentId()));
        }
        if (isPlatformWide && studentIds.isEmpty()) {
            userRepository.findByRoleOrderByCreatedAtDesc(Role.STUDENT).forEach(u -> studentIds.add(u.getId()));
        }

        List<StudentSupportSummaryDto> studentSummaries = new ArrayList<>();
        Map<String, List<TopicPerformanceDto>> categoryAgg = new LinkedHashMap<>();

        for (Long sid : studentIds) {
            UserEntity student = userRepository.findById(sid).orElse(null);
            if (student == null || student.getRole() != Role.STUDENT) continue;

            StudentLearningIntelligenceResponse sIntel = getStudentIntelligence(sid, actor);
            int passedCount = sIntel.passedQuizzesCount();
            int failedCount = Math.max(0, sIntel.totalQuizzesTaken() - passedCount);

            studentSummaries.add(new StudentSupportSummaryDto(
                    sIntel.studentId(),
                    sIntel.studentName(),
                    sIntel.studentEmail(),
                    sIntel.enrolledCoursesCount(),
                    sIntel.averageCourseProgressPercent(),
                    sIntel.averageQuizScorePercent(),
                    sIntel.totalLearningMinutes(),
                    passedCount,
                    failedCount,
                    sIntel.supportIndicator().supportLevel(),
                    sIntel.supportIndicator().reasons(),
                    sIntel.supportIndicator().lastActivityAt()
            ));

            for (TopicPerformanceDto t : sIntel.allTopics()) {
                categoryAgg.computeIfAbsent(t.topicName(), k -> new ArrayList<>()).add(t);
            }
        }

        // Sort highest support risk first
        studentSummaries.sort((a, b) -> Integer.compare(riskRank(b.supportLevel()), riskRank(a.supportLevel())));

        // Difficult topics from quiz results
        List<DifficultTopicDto> difficultTopics = new ArrayList<>();
        for (QuizEntity q : scopedQuizzes) {
            List<QuizResultEntity> results = resultRepository.findByQuizId(q.getId()).stream()
                    .filter(r -> r.getResultStatus() == ResultStatus.PUBLISHED)
                    .toList();
            if (results.isEmpty()) continue;

            int total = results.size();
            int failed = (int) results.stream().filter(r -> !Boolean.TRUE.equals(r.getPassed())).count();
            double avgScore = round1(results.stream().mapToDouble(QuizResultEntity::getPercentage).average().orElse(0.0));
            double passRate = round1(((total - failed) * 100.0) / total);

            String rating = (passRate < 60.0 || avgScore < 55.0) ? "CRITICAL"
                    : (passRate < 80.0 || avgScore < 72.0) ? "MODERATE" : "HEALTHY";

            String courseTitle = q.getCourseId() != null && courseMap.containsKey(q.getCourseId())
                    ? courseMap.get(q.getCourseId()).getTitle()
                    : (q.getCourse() != null ? q.getCourse() : "General");

            String action = "CRITICAL".equals(rating)
                    ? "Publish revision materials and assign a targeted practice quiz before retesting."
                    : ("MODERATE".equals(rating)
                    ? "Review most-missed questions in Evaluation Center and reinforce core examples."
                    : "Learners are performing well; maintain current pacing.");

            difficultTopics.add(new DifficultTopicDto(
                    q.getId(), q.getTitle(), q.getCourseId(), courseTitle,
                    total, failed, avgScore, passRate, rating, action
            ));
        }
        difficultTopics.sort(Comparator.comparingDouble(DifficultTopicDto::passRatePercent));

        // Category Mastery Distribution
        List<TopicPerformanceDto> categoryMastery = new ArrayList<>();
        categoryAgg.forEach((cat, rows) -> {
            double avgScore = round1(rows.stream().mapToDouble(TopicPerformanceDto::scorePercent).average().orElse(0.0));
            double avgQuiz = round1(rows.stream().mapToDouble(TopicPerformanceDto::quizAvgPercent).average().orElse(0.0));
            double avgProg = round1(rows.stream().mapToDouble(TopicPerformanceDto::courseProgressPercent).average().orElse(0.0));
            categoryMastery.add(new TopicPerformanceDto(
                    cat, null, cat, avgScore, avgQuiz, avgProg,
                    rows.stream().mapToInt(TopicPerformanceDto::quizAttemptsCount).sum(),
                    rows.stream().mapToInt(TopicPerformanceDto::quizzesPassedCount).sum(),
                    rows.stream().mapToInt(TopicPerformanceDto::lessonsCompleted).sum(),
                    rows.stream().mapToInt(TopicPerformanceDto::totalLessons).sum(),
                    classifyStrength(avgScore),
                    String.format(Locale.US, "Aggregated across %d learner record(s)", rows.size())
            ));
        });

        int needingSupport = (int) studentSummaries.stream()
                .filter(s -> "HIGH".equals(s.supportLevel()) || "MEDIUM".equals(s.supportLevel()))
                .count();
        double classAvgQuiz = studentSummaries.isEmpty() ? 0.0
                : round1(studentSummaries.stream().mapToDouble(StudentSupportSummaryDto::averageQuizScorePercent).average().orElse(0.0));
        double classAvgProg = studentSummaries.isEmpty() ? 0.0
                : round1(studentSummaries.stream().mapToDouble(StudentSupportSummaryDto::averageProgressPercent).average().orElse(0.0));
        int difficultCount = (int) difficultTopics.stream().filter(d -> !"HEALTHY".equals(d.difficultyRating())).count();

        List<TargetedActivityRecommendationDto> targetedRecs = buildInstructorRecommendations(
                studentSummaries, difficultTopics, scopedCourses, isPlatformWide);

        return new TeacherIntelligenceDashboardResponse(
                isPlatformWide,
                studentSummaries.size(),
                needingSupport,
                classAvgQuiz,
                classAvgProg,
                difficultTopics.size(),
                difficultCount,
                studentSummaries,
                difficultTopics,
                targetedRecs,
                categoryMastery,
                getExplainableRules()
        );
    }

    // ── Helpers & Authorization ───────────────────────────────────────────────

    private void enforceStudentReportAccess(Long studentId, AuthenticatedUserPrincipal actor) {
        if (actor.role() == Role.ADMIN) return;
        if (actor.role() == Role.STUDENT) {
            if (!actor.id().equals(studentId)) {
                throw new AccessDeniedException("Students can only access their own Learning Intelligence profile.");
            }
            return;
        }
        if (actor.role() == Role.TEACHER) {
            // Teachers may view students enrolled in their courses OR assigned to their quizzes
            boolean hasCourseLink = courseRepository.findByCreatorIdOrderByUpdatedAtDesc(actor.id()).stream()
                    .anyMatch(c -> enrollmentRepository.findByCourseIdAndStudentId(c.getId(), studentId).isPresent());
            if (hasCourseLink) return;

            boolean hasQuizLink = quizRepository.findByTeacherIdOrTeacherIdIsNullOrderByCreatedAtDesc(actor.id()).stream()
                    .anyMatch(q -> !attemptRepository.findByQuizIdAndStudentIdOrderByAttemptNumberDesc(q.getId(), studentId).isEmpty()
                            || assignmentStudentRepository.findFirstByQuizIdAndStudentId(q.getId(), studentId).isPresent());
            if (hasQuizLink) return;

            throw new AccessDeniedException("You can only view Learning Intelligence reports for students in your courses or quizzes.");
        }
        throw new AccessDeniedException("Unauthorized access.");
    }

    private AcademicSupportIndicator evaluateAcademicSupport(
            List<CourseEnrollmentEntity> enrollments,
            Map<Long, CourseProgressEntity> progressByCourse,
            List<QuizResultEntity> publishedResults,
            long totalLearningMinutes,
            LocalDateTime lastActivity,
            double compositeScore,
            double avgQuiz,
            double avgProgress
    ) {
        List<String> reasons = new ArrayList<>();
        long failedQuizzes = publishedResults.stream().filter(r -> !Boolean.TRUE.equals(r.getPassed())).count();
        boolean stalledAfterEnroll = enrollments.stream().anyMatch(e -> {
            if (e.getEnrolledAt() == null) return false;
            long days = Duration.between(e.getEnrolledAt(), LocalDateTime.now()).toDays();
            CourseProgressEntity cp = progressByCourse.get(e.getCourseId());
            double pct = cp != null && cp.getProgressPercent() != null ? cp.getProgressPercent() : 0.0;
            return days >= 7 && pct < 20.0;
        });
        boolean inactiveLong = lastActivity != null && Duration.between(lastActivity, LocalDateTime.now()).toDays() >= 7;

        String level = "LOW";
        if (!publishedResults.isEmpty() && avgQuiz < 55.0) {
            level = "HIGH";
            reasons.add(String.format(Locale.US, "Published quiz average is %.1f%% (below 55%% threshold)", avgQuiz));
        }
        if (failedQuizzes >= 2) {
            level = "HIGH";
            reasons.add(failedQuizzes + " failed assessments require targeted revision");
        }
        if (stalledAfterEnroll) {
            level = "HIGH";
            reasons.add("Course progress remains under 20% more than 7 days after enrollment");
        }

        if (!"HIGH".equals(level)) {
            if (!publishedResults.isEmpty() && avgQuiz < 70.0) {
                level = "MEDIUM";
                reasons.add(String.format(Locale.US, "Quiz average is %.1f%% (developing zone 55%%-69%%)", avgQuiz));
            }
            if (!enrollments.isEmpty() && avgProgress < 45.0) {
                level = "MEDIUM";
                reasons.add(String.format(Locale.US, "Overall course progress is %.1f%% (< 45%%)", avgProgress));
            }
            if (inactiveLong) {
                level = "MEDIUM";
                reasons.add("No recorded learning activity in the last 7+ days");
            }
        }

        if (reasons.isEmpty()) {
            reasons.add("Meeting progress and assessment benchmarks cleanly");
        }

        return new AcademicSupportIndicator(
                level,
                !"LOW".equals(level),
                reasons,
                compositeScore,
                avgQuiz,
                avgProgress,
                totalLearningMinutes,
                lastActivity
        );
    }

    private List<LearningRecommendationDto> buildPersonalizedPath(
            Long studentId,
            List<CourseEnrollmentEntity> enrollments,
            Map<Long, CourseEntity> allCourseMap,
            Map<Long, CourseProgressEntity> progressByCourse,
            List<LessonProgressEntity> lessonProgressList,
            List<QuizResultEntity> publishedResults,
            Map<Long, QuizEntity> quizMap
    ) {
        List<LearningRecommendationDto> path = new ArrayList<>();
        Set<Long> completedLessonIds = lessonProgressList.stream()
                .filter(lp -> Boolean.TRUE.equals(lp.getCompleted()))
                .map(LessonProgressEntity::getLessonId)
                .collect(Collectors.toSet());

        Map<Long, QuizResultEntity> bestResultByQuiz = new HashMap<>();
        for (QuizResultEntity r : publishedResults) {
            bestResultByQuiz.merge(r.getQuizId(), r, (a, b) -> a.getPercentage() >= b.getPercentage() ? a : b);
        }

        // 1. Recommend next incomplete lesson for active enrolled courses
        for (CourseEnrollmentEntity enr : enrollments) {
            CourseEntity course = allCourseMap.get(enr.getCourseId());
            if (course == null) continue;
            CourseProgressEntity cp = progressByCourse.get(course.getId());
            if (cp != null && Boolean.TRUE.equals(cp.getCompleted())) continue;

            List<CourseLessonEntity> lessons = lessonRepository.findByCourseIdOrderByLessonOrderAscIdAsc(course.getId());
            Optional<CourseLessonEntity> nextLesson = lessons.stream()
                    .filter(l -> !completedLessonIds.contains(l.getId()))
                    .findFirst();

            if (nextLesson.isPresent()) {
                CourseLessonEntity l = nextLesson.get();
                path.add(new LearningRecommendationDto(
                        "next-lesson-" + l.getId(),
                        "NEXT_LESSON",
                        "HIGH",
                        "Continue: " + l.getTitle(),
                        course.getTitle(),
                        cp != null && cp.getLastAccessedLessonId() != null
                                ? "Next uncompleted lesson in your active learning sequence."
                                : "Start your next module lesson to build momentum.",
                        "Open Lesson",
                        "/student/courses/" + course.getId() + "/learn"
                ));
            }
        }

        // 2. Recommend revision lessons & practice/retake quizzes for low-scoring or unattempted course quizzes
        for (CourseEnrollmentEntity enr : enrollments) {
            CourseEntity course = allCourseMap.get(enr.getCourseId());
            if (course == null) continue;
            List<CourseAssessmentLinkEntity> links = assessmentLinkRepository.findByCourseIdOrderByOrderIndexAscIdAsc(course.getId());
            for (CourseAssessmentLinkEntity link : links) {
                QuizEntity quiz = quizMap.get(link.getQuizId());
                if (quiz == null) continue;
                QuizResultEntity best = bestResultByQuiz.get(quiz.getId());

                if (best == null) {
                    path.add(new LearningRecommendationDto(
                            "practice-quiz-" + quiz.getId(),
                            "PRACTICE_QUIZ",
                            "MEDIUM",
                            "Attempt Quiz: " + quiz.getTitle(),
                            course.getTitle(),
                            "Attached course assessment required to validate topic mastery.",
                            "Take Quiz",
                            "/student/quiz/" + quiz.getId()
                    ));
                } else if (!Boolean.TRUE.equals(best.getPassed()) || best.getPercentage() < 70.0) {
                    // Suggest revision lesson from the same course if available
                    List<CourseLessonEntity> lessons = lessonRepository.findByCourseIdOrderByLessonOrderAscIdAsc(course.getId());
                    if (!lessons.isEmpty()) {
                        CourseLessonEntity rev = lessons.get(0);
                        path.add(new LearningRecommendationDto(
                                "revision-" + course.getId() + "-" + quiz.getId(),
                                "REVISION_MATERIAL",
                                "HIGH",
                                "Revise: " + rev.getTitle(),
                                course.getTitle(),
                                String.format(Locale.US, "Recommended revision because '%s' scored %.1f%%.", quiz.getTitle(), best.getPercentage()),
                                "Review Material",
                                "/student/courses/" + course.getId() + "/learn"
                        ));
                    }
                    path.add(new LearningRecommendationDto(
                            "retake-quiz-" + quiz.getId(),
                            "PRACTICE_QUIZ",
                            "HIGH",
                            "Practice & Retake: " + quiz.getTitle(),
                            course.getTitle(),
                            String.format(Locale.US, "Previous published score %.1f%% is below 70%% mastery target.", best.getPercentage()),
                            "Open Quiz",
                            "/student/quiz/" + quiz.getId()
                    ));
                }
            }
        }

        // 3. Also check directly assigned quizzes that have not been attempted yet
        assignmentStudentRepository.findByStudentIdOrderByAssignedAtDesc(studentId).forEach(asg -> {
            QuizEntity quiz = quizMap.get(asg.getQuizId());
            if (quiz != null && !bestResultByQuiz.containsKey(quiz.getId())) {
                boolean alreadyListed = path.stream().anyMatch(p -> ("practice-quiz-" + quiz.getId()).equals(p.id()));
                if (!alreadyListed && "ASSIGNED".equalsIgnoreCase(asg.getSubmissionStatus())) {
                    path.add(new LearningRecommendationDto(
                            "assigned-quiz-" + quiz.getId(),
                            "PRACTICE_QUIZ",
                            "MEDIUM",
                            "Complete Assigned Assessment: " + quiz.getTitle(),
                            quiz.getCourse() != null ? quiz.getCourse() : "General Assessment",
                            "Assigned assessment pending completion.",
                            "Start Quiz",
                            "/student/quiz/" + quiz.getId()
                    ));
                }
            }
        });

        if (path.isEmpty()) {
            path.add(new LearningRecommendationDto(
                    "explore-catalog",
                    "COURSE_COMPLETION",
                    "LOW",
                    "Explore Next Advanced Course",
                    "Xebia Academy Catalog",
                    "All current lessons and assessments are on track — discover a new skill track.",
                    "Browse Catalog",
                    "/student/catalog"
            ));
        }
        return path;
    }

    private List<LearningTimelinePoint> buildProgressTimeline(
            List<QuizResultEntity> publishedResults,
            List<LessonProgressEntity> lessonProgressList,
            List<CourseEnrollmentEntity> enrollments,
            Map<Long, CourseProgressEntity> progressByCourse,
            Map<Long, QuizEntity> quizMap,
            Map<Long, CourseEntity> courseMap
    ) {
        record RawPoint(LocalDateTime ts, LearningTimelinePoint dto) {}
        List<RawPoint> events = new ArrayList<>();

        for (QuizResultEntity r : publishedResults) {
            LocalDateTime ts = r.getPublishedAt() != null ? r.getPublishedAt() : LocalDateTime.now();
            QuizEntity q = quizMap.get(r.getQuizId());
            events.add(new RawPoint(ts, new LearningTimelinePoint(
                    ts.format(SHORT_DATE),
                    "QUIZ",
                    q != null ? q.getTitle() : "Quiz #" + r.getQuizId(),
                    round1(r.getPercentage())
            )));
        }
        for (CourseEnrollmentEntity e : enrollments) {
            CourseProgressEntity cp = progressByCourse.get(e.getCourseId());
            if (cp != null && cp.getProgressPercent() != null && cp.getLastAccessedAt() != null) {
                CourseEntity c = courseMap.get(e.getCourseId());
                events.add(new RawPoint(cp.getLastAccessedAt(), new LearningTimelinePoint(
                        cp.getLastAccessedAt().format(SHORT_DATE),
                        Boolean.TRUE.equals(cp.getCompleted()) ? "COURSE_COMPLETION" : "LESSON",
                        c != null ? c.getTitle() : "Course #" + e.getCourseId(),
                        round1(cp.getProgressPercent())
                )));
            }
        }
        events.sort(Comparator.comparing(RawPoint::ts));
        return events.stream().map(RawPoint::dto).toList();
    }

    private List<TargetedActivityRecommendationDto> buildInstructorRecommendations(
            List<StudentSupportSummaryDto> students,
            List<DifficultTopicDto> difficultTopics,
            List<CourseEntity> scopedCourses,
            boolean isPlatformWide
    ) {
        List<TargetedActivityRecommendationDto> recs = new ArrayList<>();
        long highRisk = students.stream().filter(s -> "HIGH".equals(s.supportLevel())).count();
        if (highRisk > 0) {
            recs.add(new TargetedActivityRecommendationDto(
                    "Schedule Support Check-In for High-Risk Learners",
                    highRisk + " learner(s) flagged HIGH support",
                    "Students have < 55% quiz average, multiple failed quizzes, or stalled course progress.",
                    "HIGH",
                    "Review Support Roster",
                    isPlatformWide ? "/admin/courses" : "/teacher/courses"
            ));
        }
        difficultTopics.stream().filter(d -> "CRITICAL".equals(d.difficultyRating())).limit(3).forEach(d ->
                recs.add(new TargetedActivityRecommendationDto(
                        "Reinforce Difficult Topic: " + d.topicTitle(),
                        String.format(Locale.US, "%.1f%% pass rate (%d failed)", d.passRatePercent(), d.failedAttempts()),
                        d.recommendedAction(),
                        "HIGH",
                        d.courseId() != null ? "Update Course Material" : "Inspect Evaluations",
                        d.courseId() != null && !isPlatformWide
                                ? "/teacher/courses/" + d.courseId() + "/builder"
                                : (isPlatformWide ? "/admin/assessments" : "/teacher/evaluations")
                )));

        if (recs.isEmpty() && !scopedCourses.isEmpty()) {
            recs.add(new TargetedActivityRecommendationDto(
                    "Cohort Performing Above Mastery Threshold",
                    students.size() + " active learner(s)",
                    "Consider attaching advanced optional challenge quizzes or enabling Skill Passport certificates.",
                    "LOW",
                    "Manage Courses",
                    isPlatformWide ? "/admin/courses" : "/teacher/courses"
            ));
        }
        return recs;
    }

    private LocalDateTime computeLastActivity(
            List<LessonProgressEntity> lps, List<QuizAttemptEntity> attempts, List<CourseEnrollmentEntity> enrollments) {
        LocalDateTime max = null;
        for (LessonProgressEntity lp : lps) {
            if (lp.getLastAccessedAt() != null && (max == null || lp.getLastAccessedAt().isAfter(max))) {
                max = lp.getLastAccessedAt();
            }
        }
        for (QuizAttemptEntity a : attempts) {
            LocalDateTime ts = a.getSubmittedAt() != null ? a.getSubmittedAt() : a.getStartedAt();
            if (ts != null && (max == null || ts.isAfter(max))) {
                max = ts;
            }
        }
        for (CourseEnrollmentEntity e : enrollments) {
            if (e.getEnrolledAt() != null && (max == null || e.getEnrolledAt().isAfter(max))) {
                max = e.getEnrolledAt();
            }
        }
        return max;
    }

    private String classifyStrength(double score) {
        if (score >= 75.0) return "STRONG";
        if (score >= 55.0) return "DEVELOPING";
        return "WEAK";
    }

    private int riskRank(String level) {
        return switch (level) {
            case "HIGH" -> 3;
            case "MEDIUM" -> 2;
            default -> 1;
        };
    }

    private double round1(double val) {
        return Math.round(val * 10.0) / 10.0;
    }
}
