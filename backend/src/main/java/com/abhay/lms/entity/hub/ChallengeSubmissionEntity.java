package com.abhay.lms.entity.hub;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(
        name = "challenge_submissions",
        indexes = {
                @Index(name = "idx_chs_challenge", columnList = "challenge_id"),
                @Index(name = "idx_chs_student", columnList = "student_id"),
                @Index(name = "idx_chs_status", columnList = "status")
        }
)
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ChallengeSubmissionEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "challenge_id", nullable = false)
    private ChallengeEntity challenge;

    @Column(name = "student_id", nullable = false)
    private Long studentId;

    @Column(name = "github_repo_url", nullable = false, length = 1000)
    private String githubRepoUrl;

    @Column(name = "live_demo_url", length = 1000)
    private String liveDemoUrl;

    @Column(name = "documentation_url", length = 1000)
    private String documentationUrl;

    @Column(name = "documentation_file_name", length = 255)
    private String documentationFileName;

    @Column(name = "documentation_storage_key", length = 500)
    private String documentationStorageKey;

    @Column(name = "summary_notes", columnDefinition = "TEXT")
    private String summaryNotes;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 24)
    @Builder.Default
    private ChallengeSubmissionStatus status = ChallengeSubmissionStatus.SUBMITTED;

    @Column
    private Integer score;

    @Column(name = "teacher_feedback", columnDefinition = "TEXT")
    private String teacherFeedback;

    @Column(name = "evaluated_by_id")
    private Long evaluatedById;

    @CreationTimestamp
    @Column(name = "submitted_at", nullable = false, updatable = false)
    private LocalDateTime submittedAt;

    @Column(name = "evaluated_at")
    private LocalDateTime evaluatedAt;
}
