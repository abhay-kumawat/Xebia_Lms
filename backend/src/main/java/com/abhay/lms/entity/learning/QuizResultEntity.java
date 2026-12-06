package com.abhay.lms.entity.learning;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(
    name = "quiz_results",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_result_attempt_id", columnNames = "attempt_id")
    },
    indexes = {
        @Index(name = "idx_results_student_id", columnList = "student_id"),
        @Index(name = "idx_results_quiz_id", columnList = "quiz_id")
    }
)
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class QuizResultEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "attempt_id", nullable = false, unique = true)
    private Long attemptId;

    @Column(name = "quiz_id", nullable = false)
    private Long quizId;

    @Column(name = "student_id", nullable = false)
    private Long studentId;

    @Column(name = "obtained_marks", nullable = false)
    private Double obtainedMarks;

    @Column(name = "total_marks", nullable = false)
    private Double totalMarks;

    @Column(nullable = false)
    private Double percentage;

    @Column(name = "passing_marks", nullable = false)
    private Double passingMarks;

    @Column(nullable = false)
    private Boolean passed;

    @Enumerated(EnumType.STRING)
    @Column(name = "result_status", nullable = false, length = 32)
    @Builder.Default
    private ResultStatus resultStatus = ResultStatus.UNPUBLISHED;

    @Column(name = "published_at")
    private LocalDateTime publishedAt;

    @Column(name = "published_by_id")
    private Long publishedById;
}
