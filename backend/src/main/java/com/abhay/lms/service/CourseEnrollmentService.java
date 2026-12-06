package com.abhay.lms.service;

import com.abhay.lms.dto.assessment.AssessmentDtos.AssignQuizRequest;
import com.abhay.lms.dto.course.CoursePlatformDtos.*;
import com.abhay.lms.entity.auth.AccountStatus;
import com.abhay.lms.entity.auth.PortalType;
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
public class CourseEnrollmentService {

    private final CourseEnrollmentRepository enrollmentRepository;
    private final CourseProgressRepository courseProgressRepository;
    private final CourseAssessmentLinkRepository assessmentLinkRepository;
    private final CourseLessonRepository lessonRepository;
    private final ModuleRepository moduleRepository;
    private final UserRepository userRepository;
    private final QuizRepository quizRepository;
    private final QuizAssignmentService quizAssignmentService;
    private final NotificationService notificationService;
    private final AuditLogService auditLogService;
    private final CourseAccessSupport accessSupport;

    public CourseEnrollmentService(
            CourseEnrollmentRepository enrollmentRepository,
            CourseProgressRepository courseProgressRepository,
            CourseAssessmentLinkRepository assessmentLinkRepository,
            CourseLessonRepository lessonRepository,
            ModuleRepository moduleRepository,
            UserRepository userRepository,
            QuizRepository quizRepository,
            QuizAssignmentService quizAssignmentService,
            NotificationService notificationService,
            AuditLogService auditLogService,
            CourseAccessSupport accessSupport
    ) {
        this.enrollmentRepository = enrollmentRepository;
        this.courseProgressRepository = courseProgressRepository;
        this.assessmentLinkRepository = assessmentLinkRepository;
        this.lessonRepository = lessonRepository;
        this.moduleRepository = moduleRepository;
        this.userRepository = userRepository;
        this.quizRepository = quizRepository;
        this.quizAssignmentService = quizAssignmentService;
        this.notificationService = notificationService;
        this.auditLogService = auditLogService;
        this.accessSupport = accessSupport;
    }

    public List<CourseEnrollmentDto> listCourseEnrollments(Long courseId, AuthenticatedUserPrincipal actor) {
        CourseEntity course = accessSupport.requireCourse(courseId);
        accessSupport.assertTeacherOwnsOrAdmin(course, actor);

        return toEnrollmentDtos(course, enrollmentRepository.findByCourseIdOrderByEnrolledAtDesc(courseId));
    }

    public List<CourseEnrollmentDto> toEnrollmentDtos(CourseEntity course, List<CourseEnrollmentEntity> enrollments) {
        Map<Long, CourseProgressEntity> progressMap = new HashMap<>();
        courseProgressRepository.findByCourseId(course.getId())
                .forEach(cp -> progressMap.put(cp.getStudentId(), cp));

        return enrollments.stream().map(e -> {
            CourseProgressEntity cp = progressMap.get(e.getStudentId());
            return new CourseEnrollmentDto(
                    e.getId(),
                    course.getId(),
                    course.getTitle(),
                    e.getStudentId(),
                    e.getStudentName(),
                    e.getStudentEmail(),
                    e.getEnrollmentStatus(),
                    e.getEnrollmentSource(),
                    e.getRequestMessage(),
                    e.getRejectionReason(),
                    cp != null ? cp.getProgressPercent() : 0.0,
                    cp != null ? cp.getCompletedLessonsCount() : 0,
                    cp != null ? cp.getTotalLessonsCount() : 0,
                    cp != null && Boolean.TRUE.equals(cp.getCompleted()),
                    cp != null ? cp.getCertificateId() : null,
                    e.getEnrolledAt(),
                    e.getApprovedAt(),
                    e.getCompletedAt()
            );
        }).toList();
    }

    @Transactional
    public List<CourseEnrollmentDto> enrollSelectedStudents(
            Long courseId, EnrollSelectedStudentsRequest req, AuthenticatedUserPrincipal actor) {
        CourseEntity course = accessSupport.requireCourse(courseId);
        accessSupport.assertTeacherOwnsOrAdmin(course, actor);

        String source = actor.role() == Role.ADMIN ? "ADMIN_ENROLLED" : "TEACHER_ENROLLED";
        for (Long studentId : req.studentIds()) {
            UserEntity student = userRepository.findById(studentId)
                    .orElseThrow(() -> new ResourceNotFoundException("Student not found: " + studentId));
            upsertActiveEnrollment(course, student, source, actor);
        }
        auditLogService.log(actor, "ENROLL_STUDENTS", "Course", String.valueOf(courseId),
                "Enrolled " + req.studentIds().size() + " student(s)");
        return listCourseEnrollments(courseId, actor);
    }

    @Transactional
    public List<CourseEnrollmentDto> inviteStudentsByEmail(
            Long courseId, InviteStudentsRequest req, AuthenticatedUserPrincipal actor) {
        CourseEntity course = accessSupport.requireCourse(courseId);
        accessSupport.assertTeacherOwnsOrAdmin(course, actor);

        for (String rawEmail : req.emails()) {
            if (rawEmail == null || rawEmail.isBlank()) continue;
            String email = rawEmail.trim().toLowerCase(Locale.ROOT);

            UserEntity student = userRepository.findByEmailIgnoreCase(email).orElseGet(() ->
                    userRepository.save(UserEntity.builder()
                            .email(email)
                            .fullName(email.substring(0, email.indexOf('@') > 0 ? email.indexOf('@') : email.length()))
                            .role(Role.STUDENT)
                            .assignedPortal(PortalType.STUDENT)
                            .accountStatus(AccountStatus.ACTIVE)
                            .portalAccessRevoked(false)
                            .emailVerified(false)
                            .build())
            );
            upsertActiveEnrollment(course, student, "INVITE", actor);
        }
        auditLogService.log(actor, "INVITE_COURSE_STUDENTS", "Course", String.valueOf(courseId),
                "Invited " + req.emails().size() + " email(s)");
        return listCourseEnrollments(courseId, actor);
    }

    @Transactional
    public CourseEnrollmentDto studentEnrollOrRequest(
            Long courseId, StudentSelfEnrollRequest req, AuthenticatedUserPrincipal actor) {
        CourseEntity course = accessSupport.requireCourse(courseId);
        if (course.getCourseStatus() != CourseStatus.PUBLISHED || !Boolean.TRUE.equals(course.getIsActive())) {
            throw new IllegalStateException("This course is not currently open for enrollment.");
        }
        if (course.getVisibility() == CourseVisibility.PRIVATE && course.getEnrollmentMode() == EnrollmentMode.INVITE_ONLY) {
            Optional<CourseEnrollmentEntity> existing = enrollmentRepository.findByCourseIdAndStudentId(courseId, actor.id());
            if (existing.isEmpty()) {
                throw new AccessDeniedException("This private course requires an instructor invitation.");
            }
        }

        Optional<CourseEnrollmentEntity> existingOpt = enrollmentRepository.findByCourseIdAndStudentId(courseId, actor.id());
        if (existingOpt.isPresent()) {
            CourseEnrollmentEntity existing = existingOpt.get();
            if (existing.getEnrollmentStatus() == EnrollmentStatus.ENROLLED
                    || existing.getEnrollmentStatus() == EnrollmentStatus.COMPLETED
                    || existing.getEnrollmentStatus() == EnrollmentStatus.PENDING) {
                throw new IllegalStateException("You are already " + existing.getEnrollmentStatus().name().toLowerCase(Locale.ROOT) + " in this course.");
            }
        }

        checkCapacity(course);

        UserEntity student = userRepository.findById(actor.id())
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        boolean requiresApproval = course.getEnrollmentMode() == EnrollmentMode.INVITE_ONLY;
        if (requiresApproval) {
            CourseEnrollmentEntity enrollment = existingOpt.orElseGet(() -> CourseEnrollmentEntity.builder()
                    .courseId(courseId)
                    .studentId(student.getId())
                    .build());
            enrollment.setStudentEmail(student.getEmail());
            enrollment.setStudentName(student.getFullName());
            enrollment.setEnrollmentStatus(EnrollmentStatus.PENDING);
            enrollment.setEnrollmentSource("REQUEST");
            enrollment.setRequestMessage(req != null ? req.message() : null);
            enrollment.setRejectionReason(null);
            enrollment = enrollmentRepository.save(enrollment);

            if (course.getCreatorId() != null) {
                notificationService.notify(
                        course.getCreatorId(),
                        "New Enrollment Request: " + course.getTitle(),
                        student.getFullName() + " (" + student.getEmail() + ") requested access to " + course.getTitle(),
                        NotificationType.COURSE_ENROLLMENT_REQUEST,
                        "COURSE",
                        course.getId(),
                        "/teacher/courses/" + course.getId() + "/enrollments"
                );
            }
            return toEnrollmentDtos(course, List.of(enrollment)).get(0);
        }

        CourseEnrollmentEntity active = upsertActiveEnrollment(course, student, "SELF", null);
        return toEnrollmentDtos(course, List.of(active)).get(0);
    }

    @Transactional
    public CourseEnrollmentDto decideEnrollmentRequest(
            Long courseId, Long enrollmentId, EnrollmentDecisionRequest req, AuthenticatedUserPrincipal actor) {
        CourseEntity course = accessSupport.requireCourse(courseId);
        accessSupport.assertTeacherOwnsOrAdmin(course, actor);

        CourseEnrollmentEntity enrollment = enrollmentRepository.findById(enrollmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Enrollment not found: " + enrollmentId));
        if (!enrollment.getCourseId().equals(courseId)) {
            throw new IllegalArgumentException("Enrollment does not belong to this course.");
        }

        if (Boolean.TRUE.equals(req.approve())) {
            checkCapacity(course);
            enrollment.setEnrollmentStatus(EnrollmentStatus.ENROLLED);
            enrollment.setApprovedAt(LocalDateTime.now());
            enrollment.setRejectionReason(null);
            enrollment = enrollmentRepository.save(enrollment);

            ensureCourseProgressInitialized(courseId, enrollment.getStudentId());
            assignLinkedAssessmentsToStudent(course, enrollment.getStudentId(), actor);

            notificationService.notify(
                    enrollment.getStudentId(),
                    "Enrollment Approved: " + course.getTitle(),
                    "Your enrollment request for " + course.getTitle() + " was approved. Start learning now!",
                    NotificationType.COURSE_ENROLLMENT_APPROVED,
                    "COURSE",
                    course.getId(),
                    "/student/courses/" + course.getId() + "/learn"
            );
            auditLogService.log(actor, "APPROVE_ENROLLMENT", "CourseEnrollment", String.valueOf(enrollmentId),
                    "Approved " + enrollment.getStudentEmail() + " for course #" + courseId);
        } else {
            enrollment.setEnrollmentStatus(EnrollmentStatus.REJECTED);
            enrollment.setRejectionReason(req.reason());
            enrollment = enrollmentRepository.save(enrollment);
            auditLogService.log(actor, "REJECT_ENROLLMENT", "CourseEnrollment", String.valueOf(enrollmentId),
                    "Rejected " + enrollment.getStudentEmail() + ": " + req.reason());
        }

        return toEnrollmentDtos(course, List.of(enrollment)).get(0);
    }

    @Transactional
    public void removeEnrollment(Long courseId, Long enrollmentId, AuthenticatedUserPrincipal actor) {
        CourseEntity course = accessSupport.requireCourse(courseId);
        accessSupport.assertTeacherOwnsOrAdmin(course, actor);

        CourseEnrollmentEntity enrollment = enrollmentRepository.findById(enrollmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Enrollment not found: " + enrollmentId));
        if (!enrollment.getCourseId().equals(courseId)) {
            throw new IllegalArgumentException("Enrollment does not belong to this course.");
        }

        enrollment.setEnrollmentStatus(EnrollmentStatus.REMOVED);
        enrollment.setRemovedAt(LocalDateTime.now());
        enrollmentRepository.save(enrollment);

        auditLogService.log(actor, "REMOVE_ENROLLMENT", "CourseEnrollment", String.valueOf(enrollmentId),
                "Removed " + enrollment.getStudentEmail() + " from course #" + courseId);
    }

    public CourseEnrollmentEntity upsertActiveEnrollment(
            CourseEntity course, UserEntity student, String source, AuthenticatedUserPrincipal actor) {
        Optional<CourseEnrollmentEntity> existingOpt = enrollmentRepository.findByCourseIdAndStudentId(course.getId(), student.getId());
        if (existingOpt.isPresent()) {
            CourseEnrollmentEntity existing = existingOpt.get();
            if (existing.getEnrollmentStatus() == EnrollmentStatus.ENROLLED
                    || existing.getEnrollmentStatus() == EnrollmentStatus.COMPLETED) {
                return existing;
            }
            checkCapacity(course);
            existing.setEnrollmentStatus(EnrollmentStatus.ENROLLED);
            existing.setEnrollmentSource(source);
            existing.setApprovedAt(LocalDateTime.now());
            existing.setRemovedAt(null);
            existing.setRejectionReason(null);
            CourseEnrollmentEntity saved = enrollmentRepository.save(existing);
            ensureCourseProgressInitialized(course.getId(), student.getId());
            assignLinkedAssessmentsToStudent(course, student.getId(), actor);
            return saved;
        }

        checkCapacity(course);
        CourseEnrollmentEntity created = enrollmentRepository.save(CourseEnrollmentEntity.builder()
                .courseId(course.getId())
                .studentId(student.getId())
                .studentEmail(student.getEmail())
                .studentName(student.getFullName())
                .enrollmentStatus(EnrollmentStatus.ENROLLED)
                .enrollmentSource(source)
                .invitedByUserId(actor != null ? actor.id() : null)
                .approvedAt(LocalDateTime.now())
                .build());

        ensureCourseProgressInitialized(course.getId(), student.getId());
        assignLinkedAssessmentsToStudent(course, student.getId(), actor);

        notificationService.notify(
                student.getId(),
                "Enrolled in Course: " + course.getTitle(),
                "You now have full access to " + course.getTitle() + ".",
                NotificationType.COURSE_ENROLLED,
                "COURSE",
                course.getId(),
                "/student/courses/" + course.getId() + "/learn"
        );
        return created;
    }

    private void checkCapacity(CourseEntity course) {
        if (course.getEnrollmentLimit() != null && course.getEnrollmentLimit() > 0) {
            long current = enrollmentRepository.countByCourseIdAndEnrollmentStatusIn(
                    course.getId(), List.of(EnrollmentStatus.ENROLLED, EnrollmentStatus.COMPLETED));
            if (current >= course.getEnrollmentLimit()) {
                throw new IllegalStateException("Course enrollment capacity (" + course.getEnrollmentLimit() + ") has been reached.");
            }
        }
    }

    private void ensureCourseProgressInitialized(Long courseId, Long studentId) {
        if (courseProgressRepository.findByCourseIdAndStudentId(courseId, studentId).isPresent()) {
            return;
        }
        int totalLessons = (int) lessonRepository.countByCourseIdAndIsActiveTrue(courseId);
        int totalModules = moduleRepository.findByCourseIdOrderByModuleOrderAscIdAsc(courseId).size();
        int totalReqQuizzes = (int) assessmentLinkRepository.findByCourseIdOrderByOrderIndexAscIdAsc(courseId)
                .stream().filter(a -> Boolean.TRUE.equals(a.getRequiredForCompletion())).count();

        courseProgressRepository.save(CourseProgressEntity.builder()
                .courseId(courseId)
                .studentId(studentId)
                .totalLessonsCount(totalLessons)
                .totalModulesCount(totalModules)
                .totalRequiredQuizzesCount(totalReqQuizzes)
                .progressPercent(0.0)
                .completed(false)
                .build());
    }

    private void assignLinkedAssessmentsToStudent(CourseEntity course, Long studentId, AuthenticatedUserPrincipal actor) {
        List<CourseAssessmentLinkEntity> links = assessmentLinkRepository.findByCourseIdOrderByOrderIndexAscIdAsc(course.getId());
        if (links.isEmpty()) return;

        AuthenticatedUserPrincipal issuer = actor != null
                ? actor
                : new AuthenticatedUserPrincipal(
                course.getCreatorId() != null ? course.getCreatorId() : 1L,
                course.getCreatorEmail() != null ? course.getCreatorEmail() : "instructor@xebia.com",
                course.getInstructorName() != null ? course.getInstructorName() : "Instructor",
                Role.TEACHER,
                PortalType.TEACHER
        );

        for (CourseAssessmentLinkEntity link : links) {
            quizRepository.findById(link.getQuizId()).ifPresent(quiz -> {
                try {
                    quizAssignmentService.assignQuiz(
                            quiz.getId(),
                            new AssignQuizRequest(
                                    AssignmentTargetType.STUDENTS,
                                    course.getId(),
                                    List.of(studentId),
                                    null,
                                    link.getDueDate(),
                                    "Included with course: " + course.getTitle()
                            ),
                            issuer
                    );
                } catch (Exception ignored) {
                    // Already assigned or non-blocking
                }
            });
        }
    }
}
