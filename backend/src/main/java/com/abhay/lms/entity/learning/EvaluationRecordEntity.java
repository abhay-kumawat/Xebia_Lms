package com.abhay.lms.entity.learning;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(
    name = "evaluation_records",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_eval_attempt_id", columnNames = "attempt_id")
    },
    indexes = {
        @Index(name = "idx_eval_status", columnList = "evaluation_status"),
        @Index(name = "idx_eval_evaluator", columnList = "evaluator_id")
    }
)
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EvaluationRecordEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "attempt_id", nullable = false, unique = true)
    private Long attemptId;

    @Column(name = "evaluator_id")
    private Long evaluatorId;

    @Column(name = "evaluator_name", length = 200)
    private String evaluatorName;

    @Enumerated(EnumType.STRING)
    @Column(name = "evaluation_status", nullable = false, length = 32)
    @Builder.Default
    private EvaluationStatus evaluationStatus = EvaluationStatus.DRAFT;

    @Column(name = "auto_marks", nullable = false)
    @Builder.Default
    private Double autoMarks = 0.0;

    @Column(name = "manual_marks", nullable = false)
    @Builder.Default
    private Double manualMarks = 0.0;

    @Column(name = "total_obtained_marks", nullable = false)
    @Builder.Default
    private Double totalObtainedMarks = 0.0;

    @Column(name = "overall_feedback", columnDefinition = "TEXT")
    private String overallFeedback;

    @Column(name = "evaluated_at")
    private LocalDateTime evaluatedAt;

    @Column(name = "approved_at")
    private LocalDateTime approvedAt;

    @Column(name = "published_at")
    private LocalDateTime publishedAt;
}
