package com.abhay.lms.repository;

import com.abhay.lms.entity.learning.CourseVersionHistoryEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface CourseVersionHistoryRepository extends JpaRepository<CourseVersionHistoryEntity, Long> {
    List<CourseVersionHistoryEntity> findByCourseIdOrderByVersionNumberDescCreatedAtDesc(Long courseId);
}
