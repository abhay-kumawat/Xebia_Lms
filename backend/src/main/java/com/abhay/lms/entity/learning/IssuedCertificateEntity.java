package com.abhay.lms.entity.learning;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(
    name = "issued_certificates",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_issued_certificate_code", columnNames = "certificate_id")
    },
    indexes = {
        @Index(name = "idx_ic_student_id", columnList = "student_id"),
        @Index(name = "idx_ic_quiz_id", columnList = "quiz_id"),
        @Index(name = "idx_ic_course_id", columnList = "course_id"),
        @Index(name = "idx_ic_attempt_id", columnList = "attempt_id"),
        @Index(name = "idx_ic_status", columnList = "status")
    }
)
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class IssuedCertificateEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "certificate_id", nullable = false, unique = true, length = 64)
    private String certificateId;

    @Column(name = "attempt_id")
    private Long attemptId;

    @Column(name = "result_id")
    private Long resultId;

    @Column(name = "quiz_id")
    private Long quizId;

    @Column(name = "course_id")
    private Long courseId;

    @Column(name = "certificate_type", nullable = false, length = 32)
    @Builder.Default
    private String certificateType = "QUIZ";

    @Column(name = "student_id", nullable = false)
    private Long studentId;

    @Column(name = "student_full_name", nullable = false, length = 255)
    private String studentFullName;

    @Column(name = "course_name", nullable = false, length = 255)
    private String courseName;

    @Column(name = "assessment_name", nullable = false, length = 255)
    private String assessmentName;

    @Column(name = "teacher_name", nullable = false, length = 255)
    private String teacherName;

    @Column(name = "teacher_signature_text", length = 255)
    private String teacherSignatureText;

    @Column(name = "final_score_display", nullable = false, length = 64)
    private String finalScoreDisplay;

    @Column(name = "final_percentage", nullable = false)
    private Double finalPercentage;

    @Column(name = "completion_date", nullable = false)
    private LocalDateTime completionDate;

    @CreationTimestamp
    @Column(name = "issued_at", nullable = false, updatable = false)
    private LocalDateTime issuedAt;

    @Column(name = "expires_at")
    private LocalDateTime expiresAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    @Builder.Default
    private CertificateStatus status = CertificateStatus.VALID;

    @Column(name = "revoke_reason", columnDefinition = "TEXT")
    private String revokeReason;

    @Column(name = "revoked_at")
    private LocalDateTime revokedAt;

    @Column(name = "reissue_count", nullable = false)
    @Builder.Default
    private Integer reissueCount = 0;

    @Column(name = "superseded_by_certificate_id", length = 64)
    private String supersededByCertificateId;

    @Column(name = "template_id")
    private Long templateId;

    @Column(name = "verification_hash", nullable = false, length = 128)
    private String verificationHash;
}
