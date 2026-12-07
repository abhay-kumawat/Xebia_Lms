package com.abhay.lms.entity.hub;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "ai_feature_settings")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AiFeatureConfigEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "config_key", nullable = false, unique = true, length = 64)
    @Builder.Default
    private String configKey = "PLATFORM_DEFAULT";

    @Column(name = "assistant_enabled", nullable = false)
    @Builder.Default
    private Boolean assistantEnabled = true;

    @Column(name = "socratic_mode_enabled", nullable = false)
    @Builder.Default
    private Boolean socraticModeEnabled = true;

    @Column(name = "knowledge_graph_enabled", nullable = false)
    @Builder.Default
    private Boolean knowledgeGraphEnabled = true;

    @Column(name = "challenge_arena_enabled", nullable = false)
    @Builder.Default
    private Boolean challengeArenaEnabled = true;

    @Column(name = "career_readiness_enabled", nullable = false)
    @Builder.Default
    private Boolean careerReadinessEnabled = true;

    @Column(name = "teacher_content_ai_enabled", nullable = false)
    @Builder.Default
    private Boolean teacherContentAiEnabled = true;

    @Column(name = "strict_lms_grounding", nullable = false)
    @Builder.Default
    private Boolean strictLmsGrounding = true;

    @Column(name = "max_daily_assistant_queries", nullable = false)
    @Builder.Default
    private Integer maxDailyAssistantQueries = 60;

    @Column(name = "updated_by_id")
    private Long updatedById;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;
}
