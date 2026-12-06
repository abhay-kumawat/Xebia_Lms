package com.abhay.lms.entity.learning;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(
        name = "course_progress",
        uniqueConstraints = {
                @UniqueConstraint(name = "uk_course_student_progress", columnNames = {"course_id", "student_id"})
        },
        indexes = {
                @Index(name = "idx_cp_course_id", columnList = "course_id"),
                @Index(name = "idx_cp_student_id", columnList = "student_id")
        }
)
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CourseProgressEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "course_id", nullable = false)
    private Long courseId;

    @Column(name = "student_id", nullable = false)
    private Long studentId;

    @Column(name = "completed_lessons_count", nullable = false)
    @Builder.Default
    private Integer completedLessonsCount = 0;

    @Column(name = "total_lessons_count", nullable = false)
    @Builder.Default
    private Integer totalLessonsCount = 0;

    @Column(name = "completed_modules_count", nullable = false)
    @Builder.Default
    private Integer completedModulesCount = 0;

    @Column(name = "total_modules_count", nullable = false)
    @Builder.Default
    private Integer totalModulesCount = 0;

    @Column(name = "passed_quizzes_count", nullable = false)
    @Builder.Default
    private Integer passedQuizzesCount = 0;

    @Column(name = "total_required_quizzes_count", nullable = false)
    @Builder.Default
    private Integer totalRequiredQuizzesCount = 0;

    @Column(name = "progress_percent", nullable = false)
    @Builder.Default
    private Double progressPercent = 0.0;

    @Column(name = "last_accessed_module_id")
    private Long lastAccessedModuleId;

    @Column(name = "last_accessed_lesson_id")
    private Long lastAccessedLessonId;

    @Column(name = "last_accessed_at")
    private LocalDateTime lastAccessedAt;

    @Column(nullable = false)
    @Builder.Default
    private Boolean completed = false;

    @Column(name = "completed_at")
    private LocalDateTime completedAt;

    @Column(name = "certificate_id", length = 64)
    private String certificateId;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;
}
