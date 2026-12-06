package com.abhay.lms.entity.learning;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.*;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(
    name = "quiz_questions",
    indexes = {
        @Index(name = "idx_quiz_questions_quiz_id", columnList = "quiz_id")
    }
)
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class QuizQuestionEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "quiz_id", nullable = false)
    @JsonIgnore
    @ToString.Exclude
    private QuizEntity quiz;

    @Enumerated(EnumType.STRING)
    @Column(name = "question_type", nullable = false, length = 32)
    @Builder.Default
    private QuestionType questionType = QuestionType.MCQ;

    @Column(name = "order_index", nullable = false)
    @Builder.Default
    private Integer orderIndex = 0;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String question;

    @Column(columnDefinition = "TEXT")
    private String instructions;

    @Column(name = "attachment_url", length = 1000)
    private String attachmentUrl;

    @Column(length = 500)
    private String optionA;

    @Column(length = 500)
    private String optionB;

    @Column(length = 500)
    private String optionC;

    @Column(length = 500)
    private String optionD;

    @Column(length = 64)
    private String correctAnswer; // Legacy A/B/C/D or comma-separated option labels

    @Column(name = "correct_answer_text", columnDefinition = "TEXT")
    private String correctAnswerText;

    @Column(nullable = false)
    @Builder.Default
    private Integer marks = 1;

    @Column(columnDefinition = "TEXT")
    private String explanation;

    @OneToMany(mappedBy = "question", cascade = CascadeType.ALL, fetch = FetchType.LAZY, orphanRemoval = true)
    @OrderBy("orderIndex ASC, id ASC")
    @Builder.Default
    @ToString.Exclude
    private List<QuizQuestionOptionEntity> options = new ArrayList<>();
}
