package com.abhay.lms.repository.hub;

import com.abhay.lms.entity.hub.LearningRecommendationEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface LearningRecommendationRepository extends JpaRepository<LearningRecommendationEntity, Long> {
    List<LearningRecommendationEntity> findByStudentIdAndStatusOrderByCreatedAtDesc(Long studentId, String status);
    void deleteByStudentId(Long studentId);
}
