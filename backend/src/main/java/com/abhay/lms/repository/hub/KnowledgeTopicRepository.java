package com.abhay.lms.repository.hub;

import com.abhay.lms.entity.hub.KnowledgeTopicEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface KnowledgeTopicRepository extends JpaRepository<KnowledgeTopicEntity, Long> {
    Optional<KnowledgeTopicEntity> findBySlug(String slug);
    List<KnowledgeTopicEntity> findByCourseIdOrderByOrderIndexAscIdAsc(Long courseId);
    List<KnowledgeTopicEntity> findByCourseIdInOrderByOrderIndexAscIdAsc(List<Long> courseIds);
    Optional<KnowledgeTopicEntity> findFirstByLessonId(Long lessonId);
    Optional<KnowledgeTopicEntity> findFirstByQuizId(Long quizId);
}
