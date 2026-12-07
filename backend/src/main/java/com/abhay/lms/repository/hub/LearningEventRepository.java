package com.abhay.lms.repository.hub;

import com.abhay.lms.entity.hub.LearningEventEntity;
import com.abhay.lms.entity.hub.LearningEventType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface LearningEventRepository extends JpaRepository<LearningEventEntity, Long> {
    List<LearningEventEntity> findByStudentIdOrderByOccurredAtDesc(Long studentId);
    List<LearningEventEntity> findByStudentIdAndEventTypeOrderByOccurredAtDesc(Long studentId, LearningEventType eventType);
    List<LearningEventEntity> findTop50ByOrderByOccurredAtDesc();
}
