package com.abhay.lms.entity.learning;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(
    name = "quiz_assignments",
    indexes = {
        @Index(name = "idx_qa_quiz_id", columnList = "quiz_id"),
        @Index(name = "idx_qa_teacher_id", columnList = "assigned_by_teacher_id")
    }
)
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class QuizAssignmentEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "quiz_id", nullable = false)
    @ToString.Exclude
    private QuizEntity quiz;

    @Enumerated(EnumType.STRING)
    @Column(name = "assignment_type", nullable = false, length = 32)
    private AssignmentTargetType assignmentType;

    @Column(name = "course_id")
    private Long courseId;

    @Column(name = "course_name", length = 250)
    private String courseName;

    @Column(name = "target_group_id")
    private Long targetGroupId;

    @Column(name = "target_group_name", length = 150)
    private String targetGroupName;

    @Column(name = "assigned_by_teacher_id", nullable = false)
    private Long assignedByTeacherId;

    @Column(name = "assigned_by_teacher_name", length = 200)
    private String assignedByTeacherName;

    @CreationTimestamp
    @Column(name = "assigned_at", nullable = false, updatable = false)
    private LocalDateTime assignedAt;

    @Column(name = "due_date")
    private LocalDateTime dueDate;

    @Column(columnDefinition = "TEXT")
    private String notes;
}
