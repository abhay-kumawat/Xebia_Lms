package com.abhay.lms.repository.hub;

import com.abhay.lms.entity.hub.KnowledgeTopicEdgeEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface KnowledgeTopicEdgeRepository extends JpaRepository<KnowledgeTopicEdgeEntity, Long> {
    Optional<KnowledgeTopicEdgeEntity> findByPrerequisiteTopicIdAndTargetTopicId(Long prereqId, Long targetId);
    List<KnowledgeTopicEdgeEntity> findByPrerequisiteTopicIdInOrTargetTopicIdIn(List<Long> prereqIds, List<Long> targetIds);
}
