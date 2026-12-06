package com.abhay.lms.repository;

import com.abhay.lms.entity.auth.InvitationEntity;
import com.abhay.lms.entity.auth.InvitationStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface InvitationRepository extends JpaRepository<InvitationEntity, Long> {

    Optional<InvitationEntity> findByTokenHash(String tokenHash);

    List<InvitationEntity> findByEmailIgnoreCaseOrderByCreatedAtDesc(String email);

    Optional<InvitationEntity> findFirstByEmailIgnoreCaseAndStatusOrderByCreatedAtDesc(String email, InvitationStatus status);

    long countByStatus(InvitationStatus status);

    @Query("""
        SELECT i FROM InvitationEntity i
        WHERE (:search IS NULL OR LOWER(i.fullName) LIKE LOWER(CONCAT('%', :search, '%'))
               OR LOWER(i.email) LIKE LOWER(CONCAT('%', :search, '%')))
          AND (:status IS NULL OR i.status = :status)
        """)
    Page<InvitationEntity> searchInvitations(
        @Param("search") String search,
        @Param("status") InvitationStatus status,
        Pageable pageable
    );
}
