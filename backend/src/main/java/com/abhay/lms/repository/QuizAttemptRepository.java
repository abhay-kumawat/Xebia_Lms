package com.abhay.lms.repository;

import com.abhay.lms.entity.learning.AttemptStatus;
import com.abhay.lms.entity.learning.QuizAttemptEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface QuizAttemptRepository extends JpaRepository<QuizAttemptEntity, Long> {
    List<QuizAttemptEntity> findByQuizIdAndStudentIdOrderByAttemptNumberDesc(Long quizId, Long studentId);
    List<QuizAttemptEntity> findByStudentIdOrderByStartedAtDesc(Long studentId);
    List<QuizAttemptEntity> findByQuizIdOrderBySubmittedAtDesc(Long quizId);
    List<QuizAttemptEntity> findByQuizIdInOrderByStartedAtDesc(Collection<Long> quizIds);
    List<QuizAttemptEntity> findAllByOrderByStartedAtDesc();
    Optional<QuizAttemptEntity> findFirstByQuizIdAndStudentIdAndStatusOrderByStartedAtDesc(Long quizId, Long studentId, AttemptStatus status);
    long countByQuizIdAndStudentId(Long quizId, Long studentId);
}
