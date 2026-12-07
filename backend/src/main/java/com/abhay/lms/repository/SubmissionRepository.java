package com.abhay.lms.repository;

import com.abhay.lms.entity.learning.SubmissionEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface SubmissionRepository extends JpaRepository<SubmissionEntity, Long> {
    List<SubmissionEntity> findByEmailIgnoreCaseOrderByCreatedAtDesc(String email);
}
