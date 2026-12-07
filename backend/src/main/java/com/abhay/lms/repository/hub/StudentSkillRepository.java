package com.abhay.lms.repository.hub;

import com.abhay.lms.entity.hub.StudentSkillEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface StudentSkillRepository extends JpaRepository<StudentSkillEntity, Long> {
    List<StudentSkillEntity> findByStudentIdOrderByProficiencyScoreDesc(Long studentId);
    Optional<StudentSkillEntity> findByStudentIdAndSkillId(Long studentId, Long skillId);
}
