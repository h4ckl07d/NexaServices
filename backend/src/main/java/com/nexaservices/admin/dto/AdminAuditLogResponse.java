package com.nexaservices.admin.dto;

import com.nexaservices.audit.AuditLog;

import java.time.Instant;
import java.util.UUID;

public record AdminAuditLogResponse(UUID id, UUID actorId, String eventType, String description,
                                   String ipAddress, Instant createdAt) {
    public static AdminAuditLogResponse from(AuditLog log) {
        return new AdminAuditLogResponse(log.getId(), log.getActorId(), log.getEventType(),
                log.getDescription(), log.getIpAddress(), log.getCreatedAt());
    }
}
