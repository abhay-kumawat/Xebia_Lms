package com.abhay.lms.repository.hub;

import com.abhay.lms.entity.hub.CareerRoleTemplateEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface CareerRoleTemplateRepository extends JpaRepository<CareerRoleTemplateEntity, Long> {
    Optional<CareerRoleTemplateEntity> findByRoleKey(String roleKey);
}
