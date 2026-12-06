package com.abhay.lms.service;

import com.abhay.lms.dto.assessment.AssessmentDtos.AssignQuizRequest;
import com.abhay.lms.dto.assessment.AssessmentDtos.StudentGroupCreateRequest;
import com.abhay.lms.entity.auth.AccountStatus;
import com.abhay.lms.entity.auth.Role;
import com.abhay.lms.entity.auth.UserEntity;
import com.abhay.lms.entity.learning.*;
import com.abhay.lms.exception.ResourceNotFoundException;
import com.abhay.lms.repository.*;
import com.abhay.lms.security.AuthenticatedUserPrincipal;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;

@Service
public class QuizAssignmentService {

    private final QuizRepository quizRepository;
    private final QuizAssignmentRepository assignmentRepository;
    private final QuizAssignmentStudentRepository assignmentStudentRepository;
    private final StudentGroupRepository groupRepository;
    private final StudentGroupMemberRepository groupMemberRepository;
    private final UserRepository userRepository;
    private final CourseRepository courseRepository;
    private final NotificationService notificationService;
    private final AuditLogService auditLogService;
    private final QuizManagementService quizManagementService;

    public QuizAssignmentService(
            QuizRepository quizRepository,
            QuizAssignmentRepository assignmentRepository,
            QuizAssignmentStudentRepository assignmentStudentRepository,
            StudentGroupRepository groupRepository,
            StudentGroupMemberRepository groupMemberRepository,
            UserRepository userRepository,
            CourseRepository courseRepository,
            NotificationService notificationService,
            AuditLogService auditLogService,
            QuizManagementService quizManagementService
    ) {
        this.quizRepository = quizRepository;
        this.assignmentRepository = assignmentRepository;
        this.assignmentStudentRepository = assignmentStudentRepository;
        this.groupRepository = groupRepository;
        this.groupMemberRepository = groupMemberRepository;
        this.userRepository = userRepository;
        this.courseRepository = courseRepository;
        this.notificationService = notificationService;
        this.auditLogService = auditLogService;
        this.quizManagementService = quizManagementService;
    }

    @Transactional
    public Map<String, Object> assignQuiz(Long quizId, AssignQuizRequest req, AuthenticatedUserPrincipal actor) {
        QuizEntity quiz = quizRepository.findById(quizId)
                .orElseThrow(() -> new ResourceNotFoundException("Quiz not found with id: " + quizId));
        quizManagementService.enforceQuizManagePermission(quiz, actor);

        if (quiz.getStatus() == QuizStatus.DRAFT) {
            throw new IllegalArgumentException("Please publish the quiz before assigning it to students.");
        }

        List<UserEntity> targetStudents = resolveTargetStudents(req);
        if (targetStudents.isEmpty()) {
            throw new IllegalArgumentException("No active students matched the assignment target.");
        }

        LocalDateTime effectiveDueDate = req.dueDate() != null ? req.dueDate() : quiz.getDueDateTs();
        if (req.dueDate() != null) {
            quiz.setDueDateTs(req.dueDate());
            quiz.setDueDate(req.dueDate().toLocalDate().toString());
            quizRepository.save(quiz);
        }

        String courseName = quiz.getCourse();
        if (req.courseId() != null && (courseName == null || courseName.isBlank())) {
            courseName = courseRepository.findById(req.courseId()).map(CourseEntity::getTitle).orElse(null);
        }

        String groupName = null;
        if (req.groupId() != null) {
            groupName = groupRepository.findById(req.groupId()).map(StudentGroupEntity::getName).orElse(null);
        }

        QuizAssignmentEntity assignment = QuizAssignmentEntity.builder()
                .quiz(quiz)
                .assignmentType(req.assignmentType())
                .courseId(req.courseId() != null ? req.courseId() : quiz.getCourseId())
                .courseName(courseName)
                .targetGroupId(req.groupId())
                .targetGroupName(groupName)
                .assignedByTeacherId(actor.id())
                .assignedByTeacherName(actor.fullName() != null ? actor.fullName() : actor.email())
                .dueDate(effectiveDueDate)
                .notes(req.notes())
                .build();
        assignment = assignmentRepository.save(assignment);

        int assignedCount = 0;
        for (UserEntity student : targetStudents) {
            Optional<QuizAssignmentStudentEntity> existingOpt =
                    assignmentStudentRepository.findFirstByQuizIdAndStudentId(quiz.getId(), student.getId());
            if (existingOpt.isEmpty()) {
                assignmentStudentRepository.save(QuizAssignmentStudentEntity.builder()
                        .assignment(assignment)
                        .quizId(quiz.getId())
                        .studentId(student.getId())
                        .submissionStatus("ASSIGNED")
                        .dueDate(effectiveDueDate)
                        .build());
                assignedCount++;

                notificationService.notify(
                        student.getId(),
                        "New Quiz Assigned: " + quiz.getTitle(),
                        "You have been assigned '" + quiz.getTitle() + "' (" + (quiz.getCourse() != null ? quiz.getCourse() : "General")
                                + ")." + (effectiveDueDate != null ? " Due by " + effectiveDueDate.toLocalDate() + "." : ""),
                        NotificationType.QUIZ_ASSIGNED,
                        "QUIZ",
                        quiz.getId(),
                        "/student/assessments"
                );
            }
        }

        auditLogService.log(actor, "ASSIGN_QUIZ", "QuizAssignment", String.valueOf(assignment.getId()),
                "Assigned quiz #" + quiz.getId() + " (" + req.assignmentType() + ") to " + targetStudents.size() + " students");

        return Map.of(
                "assignmentId", assignment.getId(),
                "quizId", quiz.getId(),
                "assignmentType", req.assignmentType(),
                "totalTargetedStudents", targetStudents.size(),
                "newlyAssignedStudents", assignedCount,
                "assignedAt", assignment.getAssignedAt()
        );
    }

    public List<Map<String, Object>> listAssignmentsForTeacher(AuthenticatedUserPrincipal actor) {
        List<QuizAssignmentEntity> assignments = actor.role() == Role.ADMIN
                ? assignmentRepository.findAllByOrderByAssignedAtDesc()
                : assignmentRepository.findAllByOrderByAssignedAtDesc().stream()
                        .filter(a -> actor.id().equals(a.getAssignedByTeacherId())
                                || a.getQuiz().getTeacherId() == null
                                || actor.id().equals(a.getQuiz().getTeacherId()))
                        .toList();
        return assignments.stream().map(a -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", a.getId());
            m.put("quizId", a.getQuiz().getId());
            m.put("quizTitle", a.getQuiz().getTitle());
            m.put("assignmentType", a.getAssignmentType());
            m.put("courseName", a.getCourseName());
            m.put("targetGroupName", a.getTargetGroupName());
            m.put("assignedByTeacherName", a.getAssignedByTeacherName());
            m.put("assignedAt", a.getAssignedAt());
            m.put("dueDate", a.getDueDate());
            m.put("studentsCount", assignmentStudentRepository.findByQuizId(a.getQuiz().getId()).size());
            return m;
        }).toList();
    }

    public List<Map<String, Object>> listActiveStudentsForAssignment() {
        return userRepository.findByRoleAndAccountStatus(Role.STUDENT, AccountStatus.ACTIVE).stream()
                .map(u -> {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("id", u.getId());
                    m.put("fullName", u.getFullName());
                    m.put("email", u.getEmail());
                    return m;
                }).toList();
    }

    @Transactional
    public Map<String, Object> createGroup(StudentGroupCreateRequest req, AuthenticatedUserPrincipal actor) {
        StudentGroupEntity group = groupRepository.save(StudentGroupEntity.builder()
                .name(req.name().trim())
                .description(req.description())
                .courseId(req.courseId())
                .createdByTeacherId(actor.id())
                .build());

        int memberCount = 0;
        if (req.studentIds() != null) {
            for (Long studentId : req.studentIds()) {
                if (userRepository.existsById(studentId)) {
                    groupMemberRepository.save(StudentGroupMemberEntity.builder()
                            .group(group)
                            .studentId(studentId)
                            .build());
                    memberCount++;
                }
            }
        }
        return Map.of("id", group.getId(), "name", group.getName(), "memberCount", memberCount);
    }

    public List<Map<String, Object>> listGroups(AuthenticatedUserPrincipal actor) {
        List<StudentGroupEntity> groups = actor.role() == Role.ADMIN
                ? groupRepository.findAll()
                : groupRepository.findByCreatedByTeacherIdOrderByCreatedAtDesc(actor.id());
        return groups.stream().map(g -> Map.<String, Object>of(
                "id", g.getId(),
                "name", g.getName(),
                "description", g.getDescription() != null ? g.getDescription() : "",
                "memberCount", groupMemberRepository.findByGroupId(g.getId()).size(),
                "studentIds", groupMemberRepository.findByGroupId(g.getId()).stream().map(StudentGroupMemberEntity::getStudentId).toList()
        )).toList();
    }

    private List<UserEntity> resolveTargetStudents(AssignQuizRequest req) {
        return switch (req.assignmentType()) {
            case COURSE -> userRepository.findByRoleAndAccountStatus(Role.STUDENT, AccountStatus.ACTIVE);
            case STUDENTS -> {
                if (req.studentIds() == null || req.studentIds().isEmpty()) {
                    throw new IllegalArgumentException("Please select at least one student.");
                }
                yield userRepository.findAllById(req.studentIds()).stream()
                        .filter(u -> u.getRole() == Role.STUDENT && u.getAccountStatus() == AccountStatus.ACTIVE)
                        .toList();
            }
            case GROUP -> {
                if (req.groupId() == null) {
                    throw new IllegalArgumentException("Please select a student group.");
                }
                List<Long> memberIds = groupMemberRepository.findByGroupId(req.groupId()).stream()
                        .map(StudentGroupMemberEntity::getStudentId)
                        .toList();
                yield userRepository.findAllById(memberIds).stream()
                        .filter(u -> u.getAccountStatus() == AccountStatus.ACTIVE)
                        .toList();
            }
        };
    }
}
