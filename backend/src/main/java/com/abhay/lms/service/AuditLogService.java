package com.abhay.lms.service;

import com.abhay.lms.entity.learning.AuditLogEntity;
import com.abhay.lms.repository.AuditLogRepository;
import com.abhay.lms.security.AuthenticatedUserPrincipal;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

@Service
public class AuditLogService {

    private final AuditLogRepository auditLogRepository;

    public AuditLogService(AuditLogRepository auditLogRepository) {
        this.auditLogRepository = auditLogRepository;
    }

    public void log(AuthenticatedUserPrincipal actor, String action, String entityType, String entityId, String details) {
        AuditLogEntity entry = AuditLogEntity.builder()
                .actorUserId(actor != null ? actor.id() : null)
                .actorEmail(actor != null ? actor.email() : "system")
                .actorRole(actor != null && actor.role() != null ? actor.role().name() : "SYSTEM")
                .action(action)
                .entityType(entityType)
                .entityId(entityId != null ? entityId : "")
                .details(details)
                .build();
        auditLogRepository.save(entry);
    }

    public Page<AuditLogEntity> listLogs(int page, int size) {
        return auditLogRepository.findAllByOrderByCreatedAtDesc(
                PageRequest.of(Math.max(0, page), Math.min(Math.max(1, size), 100))
        );
    }
}
