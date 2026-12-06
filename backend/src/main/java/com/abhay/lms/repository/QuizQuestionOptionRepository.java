package com.abhay.lms.repository;

import com.abhay.lms.entity.learning.*;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface QuizQuestionOptionRepository extends JpaRepository<QuizQuestionOptionEntity, Long> {
    List<QuizQuestionOptionEntity> findByQuestionIdOrderByOrderIndexAscIdAsc(Long questionId);
}
