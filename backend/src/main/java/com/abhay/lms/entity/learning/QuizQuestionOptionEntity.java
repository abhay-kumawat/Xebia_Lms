package com.abhay.lms.entity.learning;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(
    name = "quiz_question_options",
    indexes = {
        @Index(name = "idx_q_options_question_id", columnList = "question_id")
    }
)
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class QuizQuestionOptionEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "question_id", nullable = false)
    @JsonIgnore
    @ToString.Exclude
    private QuizQuestionEntity question;

    @Column(name = "option_label", nullable = false, length = 16)
    private String optionLabel; // A, B, C, ...

    @Column(name = "option_text", nullable = false, length = 1000)
    private String optionText;

    @Column(name = "is_correct", nullable = false)
    @Builder.Default
    private Boolean isCorrect = false;

    @Column(name = "order_index", nullable = false)
    @Builder.Default
    private Integer orderIndex = 0;
}
