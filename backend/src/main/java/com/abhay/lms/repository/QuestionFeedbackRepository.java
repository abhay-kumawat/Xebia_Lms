package com.abhay.lms.repository;

import com.abhay.lms.entity.learning.QuestionFeedbackEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface QuestionFeedbackRepository extends JpaRepository<QuestionFeedbackEntity, Long> {
    List<QuestionFeedbackEntity> findByEvaluationId(Long evaluationId);
    Optional<QuestionFeedbackEntity> findByEvaluationIdAndQuestionId(Long evaluationId, Long questionId);
}
