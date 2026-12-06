package com.abhay.lms.entity.learning;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(
    name = "student_groups",
    indexes = {
        @Index(name = "idx_student_groups_teacher", columnList = "created_by_teacher_id"),
        @Index(name = "idx_student_groups_course", columnList = "course_id")
    }
)
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class StudentGroupEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 150)
    private String name;

    @Column(length = 500)
    private String description;

    @Column(name = "course_id")
    private Long courseId;

    @Column(name = "created_by_teacher_id", nullable = false)
    private Long createdByTeacherId;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;
}
