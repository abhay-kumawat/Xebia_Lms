package com.abhay.lms.entity.learning;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(
    name = "student_answers",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_attempt_question_answer", columnNames = {"attempt_id", "question_id"})
    },
    indexes = {
        @Index(name = "idx_answers_attempt_id", columnList = "attempt_id")
    }
)
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class StudentAnswerEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "attempt_id", nullable = false)
    private Long attemptId;

    @Column(name = "question_id", nullable = false)
    private Long questionId;

    @Column(name = "selected_option_ids", length = 500)
    private String selectedOptionIds; // Comma-separated option IDs

    @Column(name = "selected_labels", length = 100)
    private String selectedLabels; // Legacy A/B/C/D fallback

    @Column(name = "text_answer", columnDefinition = "TEXT")
    private String textAnswer;

    @Column(name = "file_url", length = 1000)
    private String fileUrl;

    @Column(name = "file_name", length = 255)
    private String fileName;

    @Column(name = "marked_for_review", nullable = false)
    @Builder.Default
    private Boolean markedForReview = false;

    @Column(name = "is_correct")
    private Boolean isCorrect;

    @Column(name = "auto_marks_awarded")
    private Double autoMarksAwarded;

    @Column(name = "manual_marks_awarded")
    private Double manualMarksAwarded;

    @Column(name = "final_marks")
    private Double finalMarks;

    @UpdateTimestamp
    @Column(name = "answered_at")
    private LocalDateTime answeredAt;
}
