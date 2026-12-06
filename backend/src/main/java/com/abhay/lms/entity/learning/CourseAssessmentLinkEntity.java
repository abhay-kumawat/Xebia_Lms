package com.abhay.lms.entity.learning;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(
        name = "course_assessments",
        uniqueConstraints = {
                @UniqueConstraint(name = "uk_course_quiz_link", columnNames = {"course_id", "quiz_id"})
        },
        indexes = {
                @Index(name = "idx_ca_course_id", columnList = "course_id"),
                @Index(name = "idx_ca_quiz_id", columnList = "quiz_id")
        }
)
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CourseAssessmentLinkEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "course_id", nullable = false)
    private Long courseId;

    @Column(name = "module_id")
    private Long moduleId;

    @Column(name = "quiz_id", nullable = false)
    private Long quizId;

    @Enumerated(EnumType.STRING)
    @Column(name = "assessment_role", nullable = false, length = 24)
    @Builder.Default
    private CourseAssessmentRole assessmentRole = CourseAssessmentRole.QUIZ;

    @Column(name = "title_override", length = 250)
    private String titleOverride;

    @Column(name = "required_for_completion", nullable = false)
    @Builder.Default
    private Boolean requiredForCompletion = true;

    @Column(name = "passing_percent")
    private Integer passingPercent;

    @Column(name = "max_marks")
    private Integer maxMarks;

    @Column(name = "due_date")
    private LocalDateTime dueDate;

    @Column(name = "order_index", nullable = false)
    @Builder.Default
    private Integer orderIndex = 0;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;
}
