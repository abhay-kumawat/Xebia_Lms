package com.abhay.lms.repository.hub;

import com.abhay.lms.entity.hub.CareerProfileEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface CareerProfileRepository extends JpaRepository<CareerProfileEntity, Long> {
    Optional<CareerProfileEntity> findByStudentId(Long studentId);
}
