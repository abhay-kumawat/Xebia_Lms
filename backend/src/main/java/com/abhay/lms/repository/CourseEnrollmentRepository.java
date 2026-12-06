package com.abhay.lms.repository;

import com.abhay.lms.entity.learning.CourseEnrollmentEntity;
import com.abhay.lms.entity.learning.EnrollmentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CourseEnrollmentRepository extends JpaRepository<CourseEnrollmentEntity, Long> {
    Optional<CourseEnrollmentEntity> findByCourseIdAndStudentId(Long courseId, Long studentId);
    List<CourseEnrollmentEntity> findByCourseIdOrderByEnrolledAtDesc(Long courseId);
    List<CourseEnrollmentEntity> findByCourseIdAndEnrollmentStatusIn(Long courseId, List<EnrollmentStatus> statuses);
    List<CourseEnrollmentEntity> findByStudentIdOrderByUpdatedAtDesc(Long studentId);
    List<CourseEnrollmentEntity> findByStudentIdAndEnrollmentStatusIn(Long studentId, List<EnrollmentStatus> statuses);
    long countByCourseIdAndEnrollmentStatusIn(Long courseId, List<EnrollmentStatus> statuses);
    long countByCourseIdAndEnrollmentStatus(Long courseId, EnrollmentStatus status);
}
