package com.abhay.lms.entity.learning;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(
    name = "quizzes",
    indexes = {
        @Index(name = "idx_quizzes_status", columnList = "status"),
        @Index(name = "idx_quizzes_teacher_id", columnList = "teacher_id"),
        @Index(name = "idx_quizzes_course_id", columnList = "course_id")
    }
)
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class QuizEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(length = 200)
    private String course;

    @Column(name = "course_id")
    private Long courseId;

    @Column(name = "teacher_id")
    private Long teacherId;

    @Column(name = "teacher_name", length = 200)
    private String teacherName;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(columnDefinition = "TEXT")
    private String instructions;

    @Column(nullable = false)
    @Builder.Default
    private Integer durationMinutes = 30;

    @Column(nullable = false)
    @Builder.Default
    private Integer passingPercent = 60;

    @Column(name = "passing_marks")
    private Integer passingMarks;

    @Column(nullable = false)
    @Builder.Default
    private Integer totalMarks = 0;

    @Column(name = "max_attempts", nullable = false)
    @Builder.Default
    private Integer maxAttempts = 1;

    @Column(length = 50)
    private String dueDate;

    @Column(name = "start_date")
    private LocalDateTime startDate;

    @Column(name = "due_date_ts")
    private LocalDateTime dueDateTs;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    @Builder.Default
    private QuizStatus status = QuizStatus.PUBLISHED;

    @Column(name = "certificate_enabled", nullable = false)
    @Builder.Default
    private Boolean certificateEnabled = true;

    @Column(name = "certificate_template_id")
    private Long certificateTemplateId;

    @Column(name = "randomize_questions", nullable = false)
    @Builder.Default
    private Boolean randomizeQuestions = false;

    @Column(name = "randomize_options", nullable = false)
    @Builder.Default
    private Boolean randomizeOptions = false;

    @Column(name = "show_explanations", nullable = false)
    @Builder.Default
    private Boolean showExplanations = true;

    @Column(name = "allow_review_after_publish", nullable = false)
    @Builder.Default
    private Boolean allowReviewAfterPublish = true;

    @CreationTimestamp
    @Column(updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @OneToMany(mappedBy = "quiz", cascade = CascadeType.ALL, fetch = FetchType.LAZY, orphanRemoval = true)
    @OrderBy("orderIndex ASC, id ASC")
    @Builder.Default
    @ToString.Exclude
    private List<QuizQuestionEntity> questions = new ArrayList<>();
}
