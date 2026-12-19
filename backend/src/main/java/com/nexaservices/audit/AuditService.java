package com.nexaservices.audit;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

/** Records audit events for application services without exposing persistence models via controllers. */
@Service
public class AuditService {

    private final AuditLogRepository auditLogRepository;

    public AuditService(AuditLogRepository auditLogRepository) {
        this.auditLogRepository = auditLogRepository;
    }

    @Transactional
    public void record(UUID actorId, String eventType, String description, String ipAddress) {
        auditLogRepository.save(new AuditLog(actorId, eventType, description, ipAddress));
    }
}
