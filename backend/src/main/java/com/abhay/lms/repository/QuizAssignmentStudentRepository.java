package com.abhay.lms.repository;

import com.abhay.lms.entity.learning.QuizAssignmentStudentEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface QuizAssignmentStudentRepository extends JpaRepository<QuizAssignmentStudentEntity, Long> {
    List<QuizAssignmentStudentEntity> findByStudentIdOrderByAssignedAtDesc(Long studentId);
    List<QuizAssignmentStudentEntity> findByQuizId(Long quizId);
    Optional<QuizAssignmentStudentEntity> findFirstByQuizIdAndStudentId(Long quizId, Long studentId);
    boolean existsByQuizIdAndStudentId(Long quizId, Long studentId);
}
