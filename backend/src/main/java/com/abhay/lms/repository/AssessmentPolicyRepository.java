package com.abhay.lms.repository;

import com.abhay.lms.entity.learning.AssessmentPolicyEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface AssessmentPolicyRepository extends JpaRepository<AssessmentPolicyEntity, Long> {
}
