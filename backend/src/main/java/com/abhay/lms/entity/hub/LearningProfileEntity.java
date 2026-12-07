package com.abhay.lms.entity.hub;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(
        name = "learning_profiles",
        uniqueConstraints = {
                @UniqueConstraint(name = "uk_lp_student_id", columnNames = "student_id")
        },
        indexes = {
                @Index(name = "idx_lp_last_active", columnList = "last_active_date")
        }
)
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LearningProfileEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "student_id", nullable = false, unique = true)
    private Long studentId;

    @Column(name = "current_streak_days", nullable = false)
    @Builder.Default
    private Integer currentStreakDays = 0;

    @Column(name = "longest_streak_days", nullable = false)
    @Builder.Default
    private Integer longestStreakDays = 0;

    @Column(name = "last_active_date")
    private LocalDate lastActiveDate;

    @Column(name = "weekly_goal_minutes", nullable = false)
    @Builder.Default
    private Integer weeklyGoalMinutes = 180;

    @Column(name = "total_study_minutes", nullable = false)
    @Builder.Default
    private Long totalStudyMinutes = 0L;

    @Enumerated(EnumType.STRING)
    @Column(name = "preferred_ai_mode", nullable = false, length = 32)
    @Builder.Default
    private AiAssistantMode preferredAiMode = AiAssistantMode.DOUBT;

    @Column(name = "learning_focus", length = 250)
    private String learningFocus;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;
}
