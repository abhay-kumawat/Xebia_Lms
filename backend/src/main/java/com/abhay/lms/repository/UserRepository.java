package com.abhay.lms.repository;

import com.abhay.lms.entity.auth.AccountStatus;
import com.abhay.lms.entity.auth.PortalType;
import com.abhay.lms.entity.auth.Role;
import com.abhay.lms.entity.auth.UserEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<UserEntity, Long> {

    Optional<UserEntity> findByGoogleId(String googleId);

    Optional<UserEntity> findByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCase(String email);

    long countByRole(Role role);

    long countByAccountStatus(AccountStatus accountStatus);

    List<UserEntity> findByRoleAndAccountStatus(Role role, AccountStatus accountStatus);
    List<UserEntity> findByRoleOrderByCreatedAtDesc(Role role);

    @Query("""
        SELECT u FROM UserEntity u
        WHERE (:search IS NULL OR LOWER(u.fullName) LIKE LOWER(CONCAT('%', :search, '%'))
               OR LOWER(u.email) LIKE LOWER(CONCAT('%', :search, '%')))
          AND (:role IS NULL OR u.role = :role)
          AND (:status IS NULL OR u.accountStatus = :status)
          AND (:portal IS NULL OR u.assignedPortal = :portal)
        """)
    Page<UserEntity> searchUsers(
        @Param("search") String search,
        @Param("role") Role role,
        @Param("status") AccountStatus status,
        @Param("portal") PortalType portal,
        Pageable pageable
    );
}
