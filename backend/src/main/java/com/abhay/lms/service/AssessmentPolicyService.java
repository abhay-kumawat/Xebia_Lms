package com.abhay.lms.service;

import com.abhay.lms.dto.assessment.AssessmentDtos.*;
import com.abhay.lms.entity.learning.AssessmentPolicyEntity;
import com.abhay.lms.entity.learning.CertificateTemplateEntity;
import com.abhay.lms.exception.ResourceNotFoundException;
import com.abhay.lms.repository.AssessmentPolicyRepository;
import com.abhay.lms.repository.CertificateTemplateRepository;
import com.abhay.lms.security.AuthenticatedUserPrincipal;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class AssessmentPolicyService {

    private final AssessmentPolicyRepository policyRepository;
    private final CertificateTemplateRepository templateRepository;
    private final AuditLogService auditLogService;

    public AssessmentPolicyService(
            AssessmentPolicyRepository policyRepository,
            CertificateTemplateRepository templateRepository,
            AuditLogService auditLogService
    ) {
        this.policyRepository = policyRepository;
        this.templateRepository = templateRepository;
        this.auditLogService = auditLogService;
    }

    @Transactional
    public AssessmentPolicyEntity getPolicy() {
        return policyRepository.findById(1L).orElseGet(() ->
                policyRepository.save(AssessmentPolicyEntity.builder()
                        .id(1L)
                        .defaultPassingPercent(60)
                        .defaultMaxAttempts(2)
                        .certificateExpiryDays(null)
                        .allowStudentReviewAfterPublish(true)
                        .autoIssueCertificateOnPublish(true)
                        .requireAdminApprovalBeforePublish(false)
                        .build())
        );
    }

    @Transactional
    public AssessmentPolicyEntity updatePolicy(AssessmentPolicyRequest req, AuthenticatedUserPrincipal actor) {
        AssessmentPolicyEntity policy = getPolicy();
        if (req.defaultPassingPercent() != null) policy.setDefaultPassingPercent(req.defaultPassingPercent());
        if (req.defaultMaxAttempts() != null) policy.setDefaultMaxAttempts(Math.max(1, req.defaultMaxAttempts()));
        policy.setCertificateExpiryDays(req.certificateExpiryDays());
        if (req.allowStudentReviewAfterPublish() != null) {
            policy.setAllowStudentReviewAfterPublish(req.allowStudentReviewAfterPublish());
        }
        if (req.autoIssueCertificateOnPublish() != null) {
            policy.setAutoIssueCertificateOnPublish(req.autoIssueCertificateOnPublish());
        }
        if (req.requireAdminApprovalBeforePublish() != null) {
            policy.setRequireAdminApprovalBeforePublish(req.requireAdminApprovalBeforePublish());
        }
        policy.setUpdatedById(actor != null ? actor.id() : null);

        AssessmentPolicyEntity saved = policyRepository.save(policy);
        auditLogService.log(actor, "UPDATE_POLICY", "AssessmentPolicy", "1",
                "Updated global assessment policies (passing=" + saved.getDefaultPassingPercent()
                        + "%, maxAttempts=" + saved.getDefaultMaxAttempts()
                        + ", autoIssueCert=" + saved.getAutoIssueCertificateOnPublish() + ")");
        return saved;
    }

    @Transactional
    public CertificateTemplateEntity getDefaultTemplate() {
        return templateRepository.findFirstByIsDefaultTrue().orElseGet(() -> {
            List<CertificateTemplateEntity> all = templateRepository.findAll();
            if (!all.isEmpty()) return all.get(0);
            return templateRepository.save(CertificateTemplateEntity.builder()
                    .name("Xebia Executive Certificate")
                    .primaryColor("#86198F")
                    .accentColor("#FF6B00")
                    .issuerName("Xebia Academy")
                    .subtitleText("Authority in Digital Learning & Engineering Excellence")
                    .signatureTitle("Lead Technical Instructor")
                    .isDefault(true)
                    .build());
        });
    }

    public List<CertificateTemplateEntity> listTemplates() {
        getDefaultTemplate();
        return templateRepository.findAll();
    }

    @Transactional
    public CertificateTemplateEntity createOrUpdateTemplate(Long id, CertificateTemplateRequest req, AuthenticatedUserPrincipal actor) {
        CertificateTemplateEntity tpl = id != null
                ? templateRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Certificate template not found"))
                : new CertificateTemplateEntity();

        tpl.setName(req.name().trim());
        tpl.setPrimaryColor(req.primaryColor() != null && !req.primaryColor().isBlank() ? req.primaryColor().trim() : "#86198F");
        tpl.setAccentColor(req.accentColor() != null && !req.accentColor().isBlank() ? req.accentColor().trim() : "#FF6B00");
        tpl.setIssuerName(req.issuerName() != null && !req.issuerName().isBlank() ? req.issuerName().trim() : "Xebia Academy");
        tpl.setSubtitleText(req.subtitleText() != null ? req.subtitleText().trim() : "Enterprise Digital Learning");
        tpl.setSignatureTitle(req.signatureTitle() != null ? req.signatureTitle().trim() : "Authorized Instructor");

        if (Boolean.TRUE.equals(req.isDefault())) {
            templateRepository.findAll().forEach(existing -> {
                if (Boolean.TRUE.equals(existing.getIsDefault())) {
                    existing.setIsDefault(false);
                    templateRepository.save(existing);
                }
            });
            tpl.setIsDefault(true);
        }

        CertificateTemplateEntity saved = templateRepository.save(tpl);
        auditLogService.log(actor, id != null ? "UPDATE_TEMPLATE" : "CREATE_TEMPLATE",
                "CertificateTemplate", String.valueOf(saved.getId()), "Template: " + saved.getName());
        return saved;
    }
}
