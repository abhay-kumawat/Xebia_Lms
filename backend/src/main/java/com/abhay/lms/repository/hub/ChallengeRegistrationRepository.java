package com.abhay.lms.repository.hub;

import com.abhay.lms.entity.hub.ChallengeRegistrationEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ChallengeRegistrationRepository extends JpaRepository<ChallengeRegistrationEntity, Long> {
    Optional<ChallengeRegistrationEntity> findByChallengeIdAndStudentId(Long challengeId, Long studentId);
    List<ChallengeRegistrationEntity> findByStudentId(Long studentId);
    long countByChallengeId(Long challengeId);
}
