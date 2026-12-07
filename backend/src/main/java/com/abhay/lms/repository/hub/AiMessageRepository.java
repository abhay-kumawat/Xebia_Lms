package com.abhay.lms.repository.hub;

import com.abhay.lms.entity.hub.AiMessageEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface AiMessageRepository extends JpaRepository<AiMessageEntity, Long> {
    List<AiMessageEntity> findByConversationIdOrderByCreatedAtAscIdAsc(Long conversationId);
    long countBySenderAndCreatedAtAfter(String sender, LocalDateTime since);
}
