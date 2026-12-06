package com.abhay.lms.entity.learning;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(
    name = "quiz_attempts",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_quiz_student_attempt", columnNames = {"quiz_id", "student_id", "attempt_number"})
    },
    indexes = {
        @Index(name = "idx_attempts_quiz_id", columnList = "quiz_id"),
        @Index(name = "idx_attempts_student_id", columnList = "student_id"),
        @Index(name = "idx_attempts_status", columnList = "status")
    }
)
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class QuizAttemptEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "quiz_id", nullable = false)
    private Long quizId;

    @Column(name = "student_id", nullable = false)
    private Long studentId;

    @Column(name = "attempt_number", nullable = false)
    private Integer attemptNumber;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40)
    @Builder.Default
    private AttemptStatus status = AttemptStatus.IN_PROGRESS;

    @CreationTimestamp
    @Column(name = "started_at", nullable = false, updatable = false)
    private LocalDateTime startedAt;

    @Column(name = "expires_at", nullable = false)
    private LocalDateTime expiresAt;

    @Column(name = "submitted_at")
    private LocalDateTime submittedAt;

    @Column(name = "auto_submitted", nullable = false)
    @Builder.Default
    private Boolean autoSubmitted = false;

    @Column(name = "auto_graded_marks", nullable = false)
    @Builder.Default
    private Double autoGradedMarks = 0.0;

    @Column(name = "manual_marks", nullable = false)
    @Builder.Default
    private Double manualMarks = 0.0;

    @Column(name = "obtained_marks", nullable = false)
    @Builder.Default
    private Double obtainedMarks = 0.0;

    @Column(name = "total_marks", nullable = false)
    @Builder.Default
    private Double totalMarks = 0.0;

    @Column(nullable = false)
    @Builder.Default
    private Double percentage = 0.0;

    @Column(name = "correct_count", nullable = false)
    @Builder.Default
    private Integer correctCount = 0;

    @Column(name = "incorrect_count", nullable = false)
    @Builder.Default
    private Integer incorrectCount = 0;

    @Column(name = "unanswered_count", nullable = false)
    @Builder.Default
    private Integer unansweredCount = 0;

    @Column(nullable = false)
    @Builder.Default
    private Boolean passed = false;

    @Column(nullable = false)
    @Builder.Default
    private Boolean locked = false;
}
