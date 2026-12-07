package com.abhay.lms.repository.hub;

import com.abhay.lms.entity.hub.SkillSnapshotEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface SkillSnapshotRepository extends JpaRepository<SkillSnapshotEntity, Long> {
    List<SkillSnapshotEntity> findByStudentIdOrderByRecordedAtAsc(Long studentId);
}
