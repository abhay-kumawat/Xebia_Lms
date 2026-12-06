package com.abhay.lms.repository;

import com.abhay.lms.entity.learning.LessonResourceEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface LessonResourceRepository extends JpaRepository<LessonResourceEntity, Long> {
    List<LessonResourceEntity> findByLessonIdOrderByOrderIndexAscIdAsc(Long lessonId);
    List<LessonResourceEntity> findByCourseIdOrderByOrderIndexAscIdAsc(Long courseId);
}
