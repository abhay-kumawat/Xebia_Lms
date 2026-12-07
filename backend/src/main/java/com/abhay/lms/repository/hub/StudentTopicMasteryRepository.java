package com.abhay.lms.repository.hub;

import com.abhay.lms.entity.hub.StudentTopicMasteryEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface StudentTopicMasteryRepository extends JpaRepository<StudentTopicMasteryEntity, Long> {
    List<StudentTopicMasteryEntity> findByStudentId(Long studentId);
    Optional<StudentTopicMasteryEntity> findByStudentIdAndTopicId(Long studentId, Long topicId);
}
