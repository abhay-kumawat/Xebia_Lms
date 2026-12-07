package com.abhay.lms.repository;

import com.abhay.lms.entity.learning.LessonProgressEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface LessonProgressRepository extends JpaRepository<LessonProgressEntity, Long> {
    Optional<LessonProgressEntity> findByCourseIdAndStudentIdAndLessonId(Long courseId, Long studentId, Long lessonId);
    List<LessonProgressEntity> findByCourseIdAndStudentId(Long courseId, Long studentId);
    List<LessonProgressEntity> findByStudentId(Long studentId);
    long countByCourseIdAndStudentIdAndCompletedTrue(Long courseId, Long studentId);
}
