package com.abhay.lms.entity.hub;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(
        name = "career_profiles",
        uniqueConstraints = {
                @UniqueConstraint(name = "uk_cp_student_id", columnNames = "student_id")
        }
)
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CareerProfileEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "student_id", nullable = false, unique = true)
    private Long studentId;

    @Column(name = "target_role_key", length = 80)
    private String targetRoleKey;

    @Column(name = "target_role_title", length = 180)
    private String targetRoleTitle;

    @Column(name = "resume_file_name", length = 255)
    private String resumeFileName;

    @Column(name = "resume_url", length = 1000)
    private String resumeUrl;

    @Column(name = "resume_storage_key", length = 500)
    private String resumeStorageKey;

    @Column(name = "resume_uploaded_at")
    private LocalDateTime resumeUploadedAt;

    @Column(name = "extracted_text_snippet", columnDefinition = "TEXT")
    private String extractedTextSnippet;

    @Column(name = "readiness_score")
    private Double readinessScore;

    @Column(name = "readiness_formula_breakdown", columnDefinition = "TEXT")
    private String readinessFormulaBreakdown;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;
}
