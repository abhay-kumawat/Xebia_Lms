package com.abhay.lms.repository;

import com.abhay.lms.entity.learning.CourseEntity;
import com.abhay.lms.entity.learning.CourseStatus;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface CourseRepository extends JpaRepository<CourseEntity, Long> {
    Optional<CourseEntity> findBySlug(String slug);

    @EntityGraph(attributePaths = {"modules", "modules.submodules", "modules.submodules.contents"})
    @Query("SELECT c FROM CourseEntity c WHERE c.id = :id")
    Optional<CourseEntity> findByIdWithModules(@Param("id") Long id);

    @EntityGraph(attributePaths = {"category"})
    @Query("SELECT c FROM CourseEntity c")
    List<CourseEntity> findAllWithCategory();

    List<CourseEntity> findByCreatorIdOrderByUpdatedAtDesc(Long creatorId);
    List<CourseEntity> findByCreatorIdAndCourseStatusOrderByUpdatedAtDesc(Long creatorId, CourseStatus status);
    List<CourseEntity> findByCourseStatusOrderByUpdatedAtDesc(CourseStatus status);
    List<CourseEntity> findByCourseStatusAndScheduledPublishAtBefore(CourseStatus status, LocalDateTime now);
    boolean existsBySlug(String slug);
}
