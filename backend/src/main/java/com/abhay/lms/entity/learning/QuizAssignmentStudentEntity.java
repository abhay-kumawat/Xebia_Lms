package com.abhay.lms.entity.learning;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(
    name = "quiz_assignment_students",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_assignment_student", columnNames = {"assignment_id", "student_id"})
    },
    indexes = {
        @Index(name = "idx_qas_student_id", columnList = "student_id"),
        @Index(name = "idx_qas_quiz_id", columnList = "quiz_id")
    }
)
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class QuizAssignmentStudentEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "assignment_id", nullable = false)
    @ToString.Exclude
    private QuizAssignmentEntity assignment;

    @Column(name = "quiz_id", nullable = false)
    private Long quizId;

    @Column(name = "student_id", nullable = false)
    private Long studentId;

    @Column(name = "submission_status", nullable = false, length = 32)
    @Builder.Default
    private String submissionStatus = "NOT_STARTED";

    @CreationTimestamp
    @Column(name = "assigned_at", nullable = false, updatable = false)
    private LocalDateTime assignedAt;

    @Column(name = "due_date")
    private LocalDateTime dueDate;
}
