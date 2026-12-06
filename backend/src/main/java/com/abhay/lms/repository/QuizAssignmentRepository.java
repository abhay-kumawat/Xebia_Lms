package com.abhay.lms.repository;

import com.abhay.lms.entity.learning.QuizAssignmentEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface QuizAssignmentRepository extends JpaRepository<QuizAssignmentEntity, Long> {
    List<QuizAssignmentEntity> findByQuizIdOrderByAssignedAtDesc(Long quizId);
    List<QuizAssignmentEntity> findByAssignedByTeacherIdOrderByAssignedAtDesc(Long teacherId);
    List<QuizAssignmentEntity> findAllByOrderByAssignedAtDesc();
}
