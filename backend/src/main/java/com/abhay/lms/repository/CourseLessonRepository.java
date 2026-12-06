package com.abhay.lms.repository;

import com.abhay.lms.entity.learning.CourseLessonEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface CourseLessonRepository extends JpaRepository<CourseLessonEntity, Long> {
    List<CourseLessonEntity> findByCourseIdOrderByLessonOrderAscIdAsc(Long courseId);
    List<CourseLessonEntity> findByModuleIdOrderByLessonOrderAscIdAsc(Long moduleId);
    long countByCourseIdAndIsActiveTrue(Long courseId);
    void deleteByModuleId(Long moduleId);
}
