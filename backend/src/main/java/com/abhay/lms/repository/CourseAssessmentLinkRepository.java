package com.abhay.lms.repository;

import com.abhay.lms.entity.learning.CourseAssessmentLinkEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CourseAssessmentLinkRepository extends JpaRepository<CourseAssessmentLinkEntity, Long> {
    List<CourseAssessmentLinkEntity> findByCourseIdOrderByOrderIndexAscIdAsc(Long courseId);
    Optional<CourseAssessmentLinkEntity> findByCourseIdAndQuizId(Long courseId, Long quizId);
    void deleteByCourseIdAndQuizId(Long courseId, Long quizId);
}
