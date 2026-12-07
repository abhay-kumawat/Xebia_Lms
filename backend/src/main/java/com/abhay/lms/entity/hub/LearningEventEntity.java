package com.abhay.lms.entity.hub;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(
        name = "learning_events",
        indexes = {
                @Index(name = "idx_le_student_occurred", columnList = "student_id, occurred_at"),
                @Index(name = "idx_le_type", columnList = "event_type")
        }
)
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LearningEventEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "student_id", nullable = false)
    private Long studentId;

    @Enumerated(EnumType.STRING)
    @Column(name = "event_type", nullable = false, length = 36)
    private LearningEventType eventType;

    @Column(nullable = false, length = 255)
    private String title;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(name = "course_id")
    private Long courseId;

    @Column(name = "reference_id", length = 120)
    private String referenceId;

    @Column(name = "score_or_progress")
    private Double scoreOrProgress;

    @Column(name = "minutes_spent")
    private Integer minutesSpent;

    @Column(name = "occurred_at", nullable = false)
    private LocalDateTime occurredAt;
}
