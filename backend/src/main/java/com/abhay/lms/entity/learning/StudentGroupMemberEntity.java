package com.abhay.lms.entity.learning;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(
    name = "student_group_members",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_group_member", columnNames = {"group_id", "student_id"})
    },
    indexes = {
        @Index(name = "idx_sgm_group_id", columnList = "group_id"),
        @Index(name = "idx_sgm_student_id", columnList = "student_id")
    }
)
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class StudentGroupMemberEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "group_id", nullable = false)
    @ToString.Exclude
    private StudentGroupEntity group;

    @Column(name = "student_id", nullable = false)
    private Long studentId;
}
