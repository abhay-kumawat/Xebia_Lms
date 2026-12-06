package com.abhay.lms.service;

import com.abhay.lms.dto.course.CoursePlatformDtos.*;
import com.abhay.lms.entity.auth.Role;
import com.abhay.lms.entity.auth.UserEntity;
import com.abhay.lms.entity.learning.*;
import com.abhay.lms.exception.ResourceNotFoundException;
import com.abhay.lms.repository.*;
import com.abhay.lms.security.AuthenticatedUserPrincipal;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;

@Service
public class CourseProgressService {

    private final CourseRepository courseRepository;
    private final CourseEnrollmentRepository enrollmentRepository;
    private final CourseLessonRepository lessonRepository;
    private final LessonProgressRepository lessonProgressRepository;
    private final CourseProgressRepository courseProgressRepository;
    private final CourseAssessmentLinkRepository assessmentLinkRepository;
    private final QuizResultRepository quizResultRepository;
    private final UserRepository userRepository;
    private final CertificateService certificateService;
    private final NotificationService notificationService;
    private final CourseManagementService courseManagementService;
    private final CourseAccessSupport accessSupport;

    public CourseProgressService(
            CourseRepository courseRepository,
            CourseEnrollmentRepository enrollmentRepository,
            CourseLessonRepository lessonRepository,
            LessonProgressRepository lessonProgressRepository,
            CourseProgressRepository courseProgressRepository,
            CourseAssessmentLinkRepository assessmentLinkRepository,
            QuizResultRepository quizResultRepository,
            UserRepository userRepository,
            CertificateService certificateService,
            NotificationService notificationService,
            CourseManagementService courseManagementService,
            CourseAccessSupport accessSupport
    ) {
        this.courseRepository = courseRepository;
        this.enrollmentRepository = enrollmentRepository;
        this.lessonRepository = lessonRepository;
        this.lessonProgressRepository = lessonProgressRepository;
        this.courseProgressRepository = courseProgressRepository;
        this.assessmentLinkRepository = assessmentLinkRepository;
        this.quizResultRepository = quizResultRepository;
        this.userRepository = userRepository;
        this.certificateService = certificateService;
        this.notificationService = notificationService;
        this.courseManagementService = courseManagementService;
        this.accessSupport = accessSupport;
    }

    public List<CourseSummaryDto> getCatalogCourses(
            AuthenticatedUserPrincipal student, String search, Long categoryId, String level) {
        courseManagementService.activateScheduledCourses();

        Set<Long> accessiblePrivateCourseIds = new HashSet<>();
        enrollmentRepository.findByStudentIdOrderByUpdatedAtDesc(student.id()).forEach(e -> {
            if (e.getEnrollmentStatus() != EnrollmentStatus.REMOVED) {
                accessiblePrivateCourseIds.add(e.getCourseId());
            }
        });

        List<CourseEntity> published = courseRepository.findAllWithCategory().stream()
                .filter(c -> c.getCourseStatus() == CourseStatus.PUBLISHED && Boolean.TRUE.equals(c.getIsActive()))
                .filter(c -> c.getVisibility() == CourseVisibility.PUBLIC || accessiblePrivateCourseIds.contains(c.getId()))
                .filter(c -> categoryId == null || (c.getCategory() != null && c.getCategory().getId().equals(categoryId)))
                .filter(c -> level == null || level.isBlank() || "ALL".equalsIgnoreCase(level)
                        || (c.getLevel() != null && c.getLevel().equalsIgnoreCase(level.trim())))
                .filter(c -> {
                    if (search == null || search.isBlank()) return true;
                    String q = search.trim().toLowerCase(Locale.ROOT);
                    return (c.getTitle() != null && c.getTitle().toLowerCase(Locale.ROOT).contains(q))
                            || (c.getShortDescription() != null && c.getShortDescription().toLowerCase(Locale.ROOT).contains(q))
                            || (c.getDescription() != null && c.getDescription().toLowerCase(Locale.ROOT).contains(q))
                            || (c.getInstructorName() != null && c.getInstructorName().toLowerCase(Locale.ROOT).contains(q));
                })
                .toList();

        return published.stream().map(c -> accessSupport.toSummaryDto(c, student.id())).toList();
    }

    public List<CourseSummaryDto> getMyEnrolledCourses(AuthenticatedUserPrincipal student) {
        List<CourseEnrollmentEntity> enrollments = enrollmentRepository.findByStudentIdAndEnrollmentStatusIn(
                student.id(),
                List.of(EnrollmentStatus.ENROLLED, EnrollmentStatus.COMPLETED, EnrollmentStatus.PENDING)
        );
        List<Long> courseIds = enrollments.stream().map(CourseEnrollmentEntity::getCourseId).distinct().toList();
        if (courseIds.isEmpty()) return List.of();

        return courseRepository.findAllById(courseIds).stream()
                .map(c -> accessSupport.toSummaryDto(c, student.id()))
                .toList();
    }

    public CourseDetailDto getStudentCourseDetails(Long courseId, AuthenticatedUserPrincipal student) {
        CourseEntity course = accessSupport.requireCourse(courseId);
        Optional<CourseEnrollmentEntity> enr = enrollmentRepository.findByCourseIdAndStudentId(courseId, student.id());
        boolean hasEnrollmentRecord = enr.isPresent() && enr.get().getEnrollmentStatus() != EnrollmentStatus.REMOVED;

        if (student.role() == Role.STUDENT) {
            if ((course.getCourseStatus() != CourseStatus.PUBLISHED || !Boolean.TRUE.equals(course.getIsActive()))
                    && !hasEnrollmentRecord) {
                throw new AccessDeniedException("This course is not available.");
            }
            if (course.getVisibility() == CourseVisibility.PRIVATE && !hasEnrollmentRecord) {
                throw new AccessDeniedException("This private course requires an enrollment or invitation.");
            }
        }
        return accessSupport.toDetailDto(course, student.id());
    }

    @Transactional
    public CourseLearningPlayerDto getLearningPlayer(Long courseId, AuthenticatedUserPrincipal student) {
        CourseEntity course = accessSupport.requireCourse(courseId);
        assertAuthorizedToLearn(course, student);

        CourseProgressEntity cp = recalculateCourseProgress(course, student.id());
        List<ModuleDetailDto> modules = accessSupport.buildModuleTree(courseId, student.id());
        List<CourseAssessmentDto> assessments = accessSupport.buildCourseAssessments(courseId, student.id());

        return new CourseLearningPlayerDto(
                accessSupport.toSummaryDto(course, student.id()),
                course.getLearningOutcomes(),
                course.getPrerequisites(),
                course.getTargetAudience(),
                modules,
                assessments,
                cp.getProgressPercent(),
                cp.getCompletedLessonsCount(),
                cp.getTotalLessonsCount(),
                cp.getCompletedModulesCount(),
                cp.getTotalModulesCount(),
                cp.getPassedQuizzesCount(),
                cp.getTotalRequiredQuizzesCount(),
                cp.getLastAccessedModuleId(),
                cp.getLastAccessedLessonId(),
                cp.getLastAccessedAt(),
                cp.getCompleted(),
                cp.getCompletedAt(),
                cp.getCertificateId()
        );
    }

    @Transactional
    public CourseLearningPlayerDto updateLessonProgress(
            Long courseId, Long lessonId, LessonProgressUpdateRequest req, AuthenticatedUserPrincipal student) {
        CourseEntity course = accessSupport.requireCourse(courseId);
        assertAuthorizedToLearn(course, student);

        CourseLessonEntity lesson = lessonRepository.findById(lessonId)
                .orElseThrow(() -> new ResourceNotFoundException("Lesson not found: " + lessonId));
        if (!lesson.getCourseId().equals(courseId)) {
            throw new IllegalArgumentException("Lesson does not belong to this course.");
        }

        LessonProgressEntity lp = lessonProgressRepository
                .findByCourseIdAndStudentIdAndLessonId(courseId, student.id(), lessonId)
                .orElseGet(() -> LessonProgressEntity.builder()
                        .courseId(courseId)
                        .moduleId(lesson.getModule().getId())
                        .lessonId(lessonId)
                        .studentId(student.id())
                        .completed(false)
                        .lastPositionSeconds(0)
                        .timeSpentSeconds(0L)
                        .build());

        lp.setLastAccessedAt(LocalDateTime.now());
        if (req.lastPositionSeconds() != null) {
            lp.setLastPositionSeconds(Math.max(0, req.lastPositionSeconds()));
        }
        if (req.timeSpentDeltaSeconds() != null && req.timeSpentDeltaSeconds() > 0) {
            lp.setTimeSpentSeconds((lp.getTimeSpentSeconds() != null ? lp.getTimeSpentSeconds() : 0L) + req.timeSpentDeltaSeconds());
        }
        if (req.completed() != null) {
            lp.setCompleted(req.completed());
            if (Boolean.TRUE.equals(req.completed()) && lp.getCompletedAt() == null) {
                lp.setCompletedAt(LocalDateTime.now());
            } else if (Boolean.FALSE.equals(req.completed())) {
                lp.setCompletedAt(null);
            }
        }
        lessonProgressRepository.save(lp);

        CourseProgressEntity cp = courseProgressRepository.findByCourseIdAndStudentId(courseId, student.id())
                .orElseGet(() -> CourseProgressEntity.builder().courseId(courseId).studentId(student.id()).build());
        cp.setLastAccessedModuleId(lesson.getModule().getId());
        cp.setLastAccessedLessonId(lessonId);
        cp.setLastAccessedAt(LocalDateTime.now());
        courseProgressRepository.save(cp);

        recalculateCourseProgress(course, student.id());
        return getLearningPlayer(courseId, student);
    }

    @Transactional
    public CourseProgressEntity recalculateCourseProgress(CourseEntity course, Long studentId) {
        List<ModuleDetailDto> modules = accessSupport.buildModuleTree(course.getId(), studentId);
        int totalLessons = 0;
        int completedLessons = 0;
        int totalModules = modules.size();
        int completedModules = 0;

        for (ModuleDetailDto m : modules) {
            totalLessons += m.totalLessons();
            completedLessons += m.completedLessons();
            if (Boolean.TRUE.equals(m.completed())) completedModules++;
        }

        List<CourseAssessmentLinkEntity> links = assessmentLinkRepository
                .findByCourseIdOrderByOrderIndexAscIdAsc(course.getId());
        List<CourseAssessmentLinkEntity> requiredLinks = links.stream()
                .filter(l -> Boolean.TRUE.equals(l.getRequiredForCompletion()))
                .toList();

        int passedRequired = 0;
        if (!requiredLinks.isEmpty()) {
            List<Long> reqQuizIds = requiredLinks.stream().map(CourseAssessmentLinkEntity::getQuizId).toList();
            Set<Long> passedQuizIds = new HashSet<>();
            quizResultRepository.findByStudentIdAndQuizIdIn(studentId, reqQuizIds).stream()
                    .filter(r -> r.getResultStatus() == ResultStatus.PUBLISHED && Boolean.TRUE.equals(r.getPassed()))
                    .forEach(r -> passedQuizIds.add(r.getQuizId()));
            passedRequired = passedQuizIds.size();
        }

        double lessonPct = totalLessons > 0 ? (completedLessons * 100.0) / totalLessons : 0.0;
        double quizPct = requiredLinks.isEmpty() ? 100.0 : (passedRequired * 100.0) / requiredLinks.size();

        CompletionCriteria criteria = course.getCompletionCriteria() != null
                ? course.getCompletionCriteria() : CompletionCriteria.ALL_LESSONS;
        int minPct = course.getMinCompletionPercent() != null ? course.getMinCompletionPercent() : 100;

        double overallPct;
        boolean meetsCompletion;
        if (criteria == CompletionCriteria.PASS_QUIZZES) {
            overallPct = requiredLinks.isEmpty() ? lessonPct : quizPct;
            meetsCompletion = !requiredLinks.isEmpty() && passedRequired >= requiredLinks.size();
        } else if (criteria == CompletionCriteria.BOTH) {
            overallPct = requiredLinks.isEmpty() ? lessonPct : (lessonPct * 0.6 + quizPct * 0.4);
            meetsCompletion = (totalLessons > 0 && lessonPct >= minPct) && passedRequired >= requiredLinks.size();
        } else {
            overallPct = lessonPct;
            meetsCompletion = totalLessons > 0 && lessonPct >= minPct;
        }

        CourseProgressEntity cp = courseProgressRepository.findByCourseIdAndStudentId(course.getId(), studentId)
                .orElseGet(() -> CourseProgressEntity.builder().courseId(course.getId()).studentId(studentId).build());

        boolean wasAlreadyCompleted = Boolean.TRUE.equals(cp.getCompleted());
        cp.setCompletedLessonsCount(completedLessons);
        cp.setTotalLessonsCount(totalLessons);
        cp.setCompletedModulesCount(completedModules);
        cp.setTotalModulesCount(totalModules);
        cp.setPassedQuizzesCount(passedRequired);
        cp.setTotalRequiredQuizzesCount(requiredLinks.size());
        cp.setProgressPercent(Math.round(overallPct * 10.0) / 10.0);

        if (meetsCompletion) {
            cp.setCompleted(true);
            if (cp.getCompletedAt() == null) {
                cp.setCompletedAt(LocalDateTime.now());
            }
            final LocalDateTime completedAtVal = cp.getCompletedAt();
            cp = courseProgressRepository.save(cp);

            enrollmentRepository.findByCourseIdAndStudentId(course.getId(), studentId).ifPresent(enr -> {
                if (enr.getEnrollmentStatus() == EnrollmentStatus.ENROLLED) {
                    enr.setEnrollmentStatus(EnrollmentStatus.COMPLETED);
                    enr.setCompletedAt(completedAtVal);
                    enrollmentRepository.save(enr);
                }
            });

            if (!wasAlreadyCompleted) {
                notificationService.notify(
                        studentId,
                        "Course Completed: " + course.getTitle(),
                        "Congratulations! You completed all requirements for " + course.getTitle() + ".",
                        NotificationType.COURSE_COMPLETED,
                        "COURSE",
                        course.getId(),
                        "/student/certificates"
                );
            }

            if (Boolean.TRUE.equals(course.getCertificateEnabled())) {
                UserEntity student = userRepository.findById(studentId).orElse(null);
                if (student != null) {
                    IssuedCertificateEntity cert = certificateService.issueCourseCertificateIfEligible(course, student, cp);
                    if (cert != null) {
                        cp.setCertificateId(cert.getCertificateId());
                        cp = courseProgressRepository.save(cp);
                    }
                }
            }
        } else {
            cp = courseProgressRepository.save(cp);
        }
        return cp;
    }

    @Transactional
    public void syncCompletionForStudentQuizzes(Long studentId, Long quizId) {
        assessmentLinkRepository.findAll().stream()
                .filter(l -> l.getQuizId().equals(quizId))
                .forEach(link -> courseRepository.findById(link.getCourseId()).ifPresent(course ->
                        enrollmentRepository.findByCourseIdAndStudentId(course.getId(), studentId).ifPresent(enr -> {
                            if (enr.getEnrollmentStatus() == EnrollmentStatus.ENROLLED
                                    || enr.getEnrollmentStatus() == EnrollmentStatus.COMPLETED) {
                                recalculateCourseProgress(course, studentId);
                            }
                        })));
    }

    private void assertAuthorizedToLearn(CourseEntity course, AuthenticatedUserPrincipal actor) {
        if (actor.role() == Role.ADMIN) return;
        if (actor.role() == Role.TEACHER && course.getCreatorId() != null && course.getCreatorId().equals(actor.id())) {
            return;
        }
        CourseEnrollmentEntity enrollment = enrollmentRepository.findByCourseIdAndStudentId(course.getId(), actor.id())
                .orElseThrow(() -> new AccessDeniedException("You must be enrolled in this course to access its lessons."));
        if (enrollment.getEnrollmentStatus() != EnrollmentStatus.ENROLLED
                && enrollment.getEnrollmentStatus() != EnrollmentStatus.COMPLETED) {
            throw new AccessDeniedException("Your enrollment status (" + enrollment.getEnrollmentStatus() + ") does not permit course access.");
        }
    }
}
