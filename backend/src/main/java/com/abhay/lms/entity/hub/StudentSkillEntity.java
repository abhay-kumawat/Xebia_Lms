package com.abhay.lms.entity.hub;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(
        name = "student_skills",
        uniqueConstraints = {
                @UniqueConstraint(name = "uk_student_skill", columnNames = {"student_id", "skill_id"})
        },
        indexes = {
                @Index(name = "idx_ss_student_id", columnList = "student_id"),
                @Index(name = "idx_ss_score", columnList = "proficiency_score")
        }
)
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class StudentSkillEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "student_id", nullable = false)
    private Long studentId;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "skill_id", nullable = false)
    private SkillEntity skill;

    @Column(name = "proficiency_score", nullable = false)
    @Builder.Default
    private Double proficiencyScore = 0.0;

    @Column(name = "proficiency_level", nullable = false, length = 32)
    @Builder.Default
    private String proficiencyLevel = "FOUNDATIONAL";

    @Column(name = "evidence_count", nullable = false)
    @Builder.Default
    private Integer evidenceCount = 0;

    @Column(name = "course_evidence_score")
    private Double courseEvidenceScore;

    @Column(name = "quiz_evidence_score")
    private Double quizEvidenceScore;

    @Column(name = "assignment_evidence_score")
    private Double assignmentEvidenceScore;

    @Column(name = "project_evidence_score")
    private Double projectEvidenceScore;

    @Column(name = "evaluation_evidence_score")
    private Double evaluationEvidenceScore;

    @Column(name = "evidence_summary", columnDefinition = "TEXT")
    private String evidenceSummary;

    @UpdateTimestamp
    @Column(name = "last_assessed_at")
    private LocalDateTime lastAssessedAt;
}
