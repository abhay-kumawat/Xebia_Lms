package com.abhay.lms.repository.hub;

import com.abhay.lms.entity.hub.AiConversationEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface AiConversationRepository extends JpaRepository<AiConversationEntity, Long> {
    List<AiConversationEntity> findByUserIdOrderByUpdatedAtDesc(Long userId);
    long countByUpdatedAtAfter(LocalDateTime since);
}
