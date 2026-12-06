package com.abhay.lms.repository;

import com.abhay.lms.entity.learning.QuizResultEntity;
import com.abhay.lms.entity.learning.ResultStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface QuizResultRepository extends JpaRepository<QuizResultEntity, Long> {
    Optional<QuizResultEntity> findByAttemptId(Long attemptId);
    List<QuizResultEntity> findByStudentIdAndResultStatus(Long studentId, ResultStatus status);
    List<QuizResultEntity> findByQuizId(Long quizId);
    List<QuizResultEntity> findByQuizIdIn(List<Long> quizIds);
    List<QuizResultEntity> findByStudentIdAndQuizIdIn(Long studentId, List<Long> quizIds);
}
