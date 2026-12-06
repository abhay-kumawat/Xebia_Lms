package com.abhay.lms.repository;

import com.abhay.lms.entity.learning.CertificateTemplateEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface CertificateTemplateRepository extends JpaRepository<CertificateTemplateEntity, Long> {
    Optional<CertificateTemplateEntity> findFirstByIsDefaultTrue();
}
