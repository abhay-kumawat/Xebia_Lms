package com.abhay.lms.repository;

import com.abhay.lms.entity.learning.StudentGroupEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface StudentGroupRepository extends JpaRepository<StudentGroupEntity, Long> {
    List<StudentGroupEntity> findByCreatedByTeacherIdOrderByCreatedAtDesc(Long teacherId);
}
