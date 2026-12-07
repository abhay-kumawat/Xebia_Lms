package com.abhay.lms.entity.hub;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(
        name = "challenge_registrations",
        uniqueConstraints = {
                @UniqueConstraint(name = "uk_ch_reg_student", columnNames = {"challenge_id", "student_id"})
        },
        indexes = {
                @Index(name = "idx_chr_student", columnList = "student_id"),
                @Index(name = "idx_chr_challenge", columnList = "challenge_id")
        }
)
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ChallengeRegistrationEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "challenge_id", nullable = false)
    @ToString.Exclude
    private ChallengeEntity challenge;

    @Column(name = "student_id", nullable = false)
    private Long studentId;

    @CreationTimestamp
    @Column(name = "registered_at", nullable = false, updatable = false)
    private LocalDateTime registeredAt;
}
