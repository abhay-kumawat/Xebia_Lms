package com.abhay.lms.entity.hub;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(
        name = "skill_snapshots",
        indexes = {
                @Index(name = "idx_ssnap_student", columnList = "student_id"),
                @Index(name = "idx_ssnap_recorded", columnList = "recorded_at")
        }
)
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SkillSnapshotEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "student_id", nullable = false)
    private Long studentId;

    @Column(name = "skill_name", nullable = false, length = 160)
    private String skillName;

    @Column(name = "score_percent", nullable = false)
    private Double scorePercent;

    @Column(name = "source_type", nullable = false, length = 40)
    private String sourceType; // COURSE, QUIZ, ASSIGNMENT, CHALLENGE, EVALUATION, RESUME

    @Column(name = "source_title", length = 250)
    private String sourceTitle;

    @CreationTimestamp
    @Column(name = "recorded_at", nullable = false, updatable = false)
    private LocalDateTime recordedAt;
}
