package com.abhay.lms.repository;

import com.abhay.lms.entity.learning.CertificateStatus;
import com.abhay.lms.entity.learning.IssuedCertificateEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface IssuedCertificateRepository extends JpaRepository<IssuedCertificateEntity, Long> {
    Optional<IssuedCertificateEntity> findByCertificateIdIgnoreCase(String certificateId);
    Optional<IssuedCertificateEntity> findFirstByAttemptIdAndStatus(Long attemptId, CertificateStatus status);
    List<IssuedCertificateEntity> findByStudentIdOrderByIssuedAtDesc(Long studentId);
    List<IssuedCertificateEntity> findAllByOrderByIssuedAtDesc();
    long countByStatus(CertificateStatus status);
    boolean existsByAttemptIdAndStatus(Long attemptId, CertificateStatus status);
    Optional<IssuedCertificateEntity> findFirstByCourseIdAndStudentIdAndCertificateTypeAndStatus(
            Long courseId, Long studentId, String certificateType, CertificateStatus status);
    List<IssuedCertificateEntity> findByCourseId(Long courseId);
}
