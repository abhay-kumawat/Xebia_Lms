package com.abhay.lms.entity.learning;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "assessment_policies")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AssessmentPolicyEntity {

    @Id
    private Long id; // Singleton = 1L

    @Column(name = "default_passing_percent", nullable = false)
    @Builder.Default
    private Integer defaultPassingPercent = 60;

    @Column(name = "default_max_attempts", nullable = false)
    @Builder.Default
    private Integer defaultMaxAttempts = 2;

    @Column(name = "certificate_expiry_days")
    private Integer certificateExpiryDays; // Nullable = never expires

    @Column(name = "allow_student_review_after_publish", nullable = false)
    @Builder.Default
    private Boolean allowStudentReviewAfterPublish = true;

    @Column(name = "auto_issue_certificate_on_publish", nullable = false)
    @Builder.Default
    private Boolean autoIssueCertificateOnPublish = true;

    @Column(name = "require_admin_approval_before_publish", nullable = false)
    @Builder.Default
    private Boolean requireAdminApprovalBeforePublish = false;

    @Column(name = "require_admin_approval_for_course", nullable = false)
    @Builder.Default
    private Boolean requireAdminApprovalForCourse = false;

    @Column(name = "updated_by_id")
    private Long updatedById;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;
}
