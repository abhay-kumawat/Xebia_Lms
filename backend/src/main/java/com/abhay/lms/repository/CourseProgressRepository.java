package com.abhay.lms.repository;

import com.abhay.lms.entity.learning.CourseProgressEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CourseProgressRepository extends JpaRepository<CourseProgressEntity, Long> {
    Optional<CourseProgressEntity> findByCourseIdAndStudentId(Long courseId, Long studentId);
    List<CourseProgressEntity> findByCourseId(Long courseId);
    List<CourseProgressEntity> findByStudentId(Long studentId);
}
