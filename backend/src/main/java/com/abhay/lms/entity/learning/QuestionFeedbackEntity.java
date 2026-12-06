package com.abhay.lms.entity.learning;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(
    name = "question_feedback",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_eval_question_feedback", columnNames = {"evaluation_id", "question_id"})
    }
)
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class QuestionFeedbackEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "evaluation_id", nullable = false)
    private Long evaluationId;

    @Column(name = "answer_id")
    private Long answerId;

    @Column(name = "question_id", nullable = false)
    private Long questionId;

    @Column(name = "marks_awarded")
    private Double marksAwarded;

    @Column(columnDefinition = "TEXT")
    private String comment;
}
