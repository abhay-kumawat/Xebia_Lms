package com.abhay.lms.entity.hub;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(
        name = "student_topic_mastery",
        uniqueConstraints = {
                @UniqueConstraint(name = "uk_student_topic_mastery", columnNames = {"student_id", "topic_id"})
        },
        indexes = {
                @Index(name = "idx_stm_student", columnList = "student_id"),
                @Index(name = "idx_stm_state", columnList = "mastery_state")
        }
)
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class StudentTopicMasteryEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "student_id", nullable = false)
    private Long studentId;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "topic_id", nullable = false)
    private KnowledgeTopicEntity topic;

    @Enumerated(EnumType.STRING)
    @Column(name = "mastery_state", nullable = false, length = 32)
    @Builder.Default
    private TopicMasteryState masteryState = TopicMasteryState.NOT_STARTED;

    @Column(name = "mastery_score", nullable = false)
    @Builder.Default
    private Double masteryScore = 0.0;

    @Column(name = "evidence_notes", columnDefinition = "TEXT")
    private String evidenceNotes;

    @UpdateTimestamp
    @Column(name = "last_evaluated_at")
    private LocalDateTime lastEvaluatedAt;
}
