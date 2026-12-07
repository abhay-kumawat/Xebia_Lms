package com.abhay.lms.repository.hub;

import com.abhay.lms.entity.hub.ChallengeSubmissionEntity;
import com.abhay.lms.entity.hub.ChallengeSubmissionStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ChallengeSubmissionRepository extends JpaRepository<ChallengeSubmissionEntity, Long> {
    List<ChallengeSubmissionEntity> findByChallengeIdOrderBySubmittedAtDesc(Long challengeId);
    List<ChallengeSubmissionEntity> findByStudentIdOrderBySubmittedAtDesc(Long studentId);
    Optional<ChallengeSubmissionEntity> findFirstByChallengeIdAndStudentIdOrderBySubmittedAtDesc(Long challengeId, Long studentId);
    List<ChallengeSubmissionEntity> findByStatus(ChallengeSubmissionStatus status);
    List<ChallengeSubmissionEntity> findByChallengeIdInOrderBySubmittedAtDesc(List<Long> challengeIds);
}
