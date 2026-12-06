package com.abhay.lms.entity.learning;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(
        name = "course_enrollments",
        uniqueConstraints = {
                @UniqueConstraint(name = "uk_course_student_enrollment", columnNames = {"course_id", "student_id"})
        },
        indexes = {
                @Index(name = "idx_ce_course_id", columnList = "course_id"),
                @Index(name = "idx_ce_student_id", columnList = "student_id"),
                @Index(name = "idx_ce_status", columnList = "enrollment_status")
        }
)
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CourseEnrollmentEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "course_id", nullable = false)
    private Long courseId;

    @Column(name = "student_id", nullable = false)
    private Long studentId;

    @Column(name = "student_email", nullable = false, length = 255)
    private String studentEmail;

    @Column(name = "student_name", nullable = false, length = 255)
    private String studentName;

    @Enumerated(EnumType.STRING)
    @Column(name = "enrollment_status", nullable = false, length = 24)
    @Builder.Default
    private EnrollmentStatus enrollmentStatus = EnrollmentStatus.ENROLLED;

    @Column(name = "enrollment_source", nullable = false, length = 32)
    @Builder.Default
    private String enrollmentSource = "SELF";

    @Column(name = "invited_by_user_id")
    private Long invitedByUserId;

    @Column(name = "invitation_token_hash", length = 128)
    private String invitationTokenHash;

    @Column(name = "request_message", columnDefinition = "TEXT")
    private String requestMessage;

    @Column(name = "rejection_reason", columnDefinition = "TEXT")
    private String rejectionReason;

    @CreationTimestamp
    @Column(name = "enrolled_at", nullable = false, updatable = false)
    private LocalDateTime enrolledAt;

    @Column(name = "approved_at")
    private LocalDateTime approvedAt;

    @Column(name = "completed_at")
    private LocalDateTime completedAt;

    @Column(name = "removed_at")
    private LocalDateTime removedAt;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;
}
