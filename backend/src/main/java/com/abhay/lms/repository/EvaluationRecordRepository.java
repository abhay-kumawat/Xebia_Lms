package com.abhay.lms.repository;

import com.abhay.lms.entity.learning.EvaluationRecordEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface EvaluationRecordRepository extends JpaRepository<EvaluationRecordEntity, Long> {
    Optional<EvaluationRecordEntity> findByAttemptId(Long attemptId);
}
