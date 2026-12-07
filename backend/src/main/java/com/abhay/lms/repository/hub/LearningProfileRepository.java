package com.abhay.lms.repository.hub;

import com.abhay.lms.entity.hub.LearningProfileEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface LearningProfileRepository extends JpaRepository<LearningProfileEntity, Long> {
    Optional<LearningProfileEntity> findByStudentId(Long studentId);
}
