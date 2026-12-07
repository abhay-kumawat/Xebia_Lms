package com.abhay.lms.entity.hub;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(
        name = "resume_extracted_skills",
        indexes = {
                @Index(name = "idx_res_profile", columnList = "career_profile_id"),
                @Index(name = "idx_res_student", columnList = "student_id")
        }
)
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ResumeExtractedSkillEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "career_profile_id", nullable = false)
    @ToString.Exclude
    private CareerProfileEntity careerProfile;

    @Column(name = "student_id", nullable = false)
    private Long studentId;

    @Column(name = "skill_name", nullable = false, length = 160)
    private String skillName;

    @Column(name = "matched_source", nullable = false, length = 40)
    @Builder.Default
    private String matchedSource = "RESUME_TEXT";

    @Column(name = "confidence_label", nullable = false, length = 24)
    @Builder.Default
    private String confidenceLabel = "DETECTED";

    @CreationTimestamp
    @Column(name = "extracted_at", nullable = false, updatable = false)
    private LocalDateTime extractedAt;
}
