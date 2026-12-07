package com.abhay.lms.entity.hub;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(
        name = "learning_recommendations",
        indexes = {
                @Index(name = "idx_lr_student_status", columnList = "student_id, status")
        }
)
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LearningRecommendationEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "student_id", nullable = false)
    private Long studentId;

    @Column(name = "recommendation_type", nullable = false, length = 48)
    private String recommendationType;

    @Column(nullable = false, length = 16)
    @Builder.Default
    private String priority = "MEDIUM";

    @Column(nullable = false, length = 255)
    private String title;

    @Column(columnDefinition = "TEXT")
    private String reason;

    @Column(name = "target_route", length = 255)
    private String targetRoute;

    @Column(name = "course_id")
    private Long courseId;

    @Column(name = "topic_id")
    private Long topicId;

    @Column(nullable = false, length = 24)
    @Builder.Default
    private String status = "ACTIVE"; // ACTIVE, COMPLETED, DISMISSED

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;
}
