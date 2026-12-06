package com.abhay.lms.repository;

import com.abhay.lms.entity.learning.StudentAnswerEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface StudentAnswerRepository extends JpaRepository<StudentAnswerEntity, Long> {
    List<StudentAnswerEntity> findByAttemptIdOrderByIdAsc(Long attemptId);
    Optional<StudentAnswerEntity> findByAttemptIdAndQuestionId(Long attemptId, Long questionId);
}
