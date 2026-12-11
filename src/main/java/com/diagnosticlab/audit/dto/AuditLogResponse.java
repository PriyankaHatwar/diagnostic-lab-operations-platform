
package com.diagnosticlab.audit.dto;

import java.time.LocalDateTime;

import com.diagnosticlab.audit.domain.AuditLog;
import com.fasterxml.jackson.databind.JsonNode;

public class AuditLogResponse {

    private Long id;
    private Long organizationId;
    private Long actorUserId;
    private String action;
    private String entityType;
    private Long entityId;
    private JsonNode oldValues;
    private JsonNode newValues;
    private String ipAddress;
    private LocalDateTime createdAt;

    public AuditLogResponse(AuditLog auditLog) {
        this.id = auditLog.getId();
        this.organizationId = auditLog.getOrganizationId();
        this.actorUserId = auditLog.getActorUserId();
        this.action = auditLog.getAction();
        this.entityType = auditLog.getEntityType();
        this.entityId = auditLog.getEntityId();
        this.oldValues = auditLog.getOldValues();
        this.newValues = auditLog.getNewValues();
        this.ipAddress = auditLog.getIpAddress();
        this.createdAt = auditLog.getCreatedAt();
    }

    public Long getId() {
        return id;
    }

    public Long getOrganizationId() {
        return organizationId;
    }

    public Long getActorUserId() {
        return actorUserId;
    }

    public String getAction() {
        return action;
    }

    public String getEntityType() {
        return entityType;
    }

    public Long getEntityId() {
        return entityId;
    }

    public JsonNode getOldValues() {
        return oldValues;
    }

    public JsonNode getNewValues() {
        return newValues;
    }

    public String getIpAddress() {
        return ipAddress;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
