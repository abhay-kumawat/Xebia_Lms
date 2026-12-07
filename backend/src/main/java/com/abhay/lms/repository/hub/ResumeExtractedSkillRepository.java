package com.abhay.lms.repository.hub;

import com.abhay.lms.entity.hub.ResumeExtractedSkillEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ResumeExtractedSkillRepository extends JpaRepository<ResumeExtractedSkillEntity, Long> {
    List<ResumeExtractedSkillEntity> findByStudentIdOrderByExtractedAtDesc(Long studentId);
    void deleteByCareerProfileId(Long careerProfileId);
}
