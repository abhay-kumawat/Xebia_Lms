package com.abhay.lms.repository.hub;

import com.abhay.lms.entity.hub.ChallengeEntity;
import com.abhay.lms.entity.hub.ChallengeStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ChallengeRepository extends JpaRepository<ChallengeEntity, Long> {
    Optional<ChallengeEntity> findBySlug(String slug);
    List<ChallengeEntity> findByStatusOrderByCreatedAtDesc(ChallengeStatus status);
    List<ChallengeEntity> findByCreatedByIdOrderByCreatedAtDesc(Long createdById);
    List<ChallengeEntity> findAllByOrderByCreatedAtDesc();
}
