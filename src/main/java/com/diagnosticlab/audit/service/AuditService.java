
package com.diagnosticlab.audit.service;

import java.time.LocalDateTime;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.diagnosticlab.audit.domain.AuditLog;
import com.diagnosticlab.audit.dto.AuditLogResponse;
import com.diagnosticlab.audit.repository.AuditLogRepository;
import com.diagnosticlab.iam.service.OrganizationAuthorizationService;
import com.fasterxml.jackson.databind.JsonNode;

@Service
public class AuditService {

    private final AuditLogRepository auditLogRepository;
    private final OrganizationAuthorizationService authorizationService;

    public AuditService(
            AuditLogRepository auditLogRepository,
            OrganizationAuthorizationService authorizationService) {

        this.auditLogRepository = auditLogRepository;
        this.authorizationService = authorizationService;
    }

    @Transactional
    public AuditLog record(
            Long organizationId,
            String action,
            String entityType,
            Long entityId,
            JsonNode oldValues,
            JsonNode newValues,
            String ipAddress) {

        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null
                || !(authentication.getPrincipal() instanceof Jwt)) {
            throw new IllegalStateException(
                    "Authenticated user is required for audit logging.");
        }

        Jwt jwt = (Jwt) authentication.getPrincipal();
        Long actorUserId = Long.valueOf(jwt.getSubject());

        AuditLog auditLog = new AuditLog();
        auditLog.setOrganizationId(organizationId);
        auditLog.setActorUserId(actorUserId);
        auditLog.setAction(action);
        auditLog.setEntityType(entityType);
        auditLog.setEntityId(entityId);
        auditLog.setOldValues(oldValues);
        auditLog.setNewValues(newValues);
        auditLog.setIpAddress(ipAddress);

        return auditLogRepository.save(auditLog);
    }

    @Transactional(readOnly = true)
    public Page<AuditLogResponse> getAuditLogs(
            Long organizationId,
            String action,
            String entityType,
            LocalDateTime startDate,
            LocalDateTime endDate,
            Pageable pageable) {

        authorizationService.verifyOrganizationAdmin(organizationId);

        if (startDate != null && endDate != null
                && startDate.isAfter(endDate)) {
            throw new IllegalArgumentException(
                    "Start date must not be after end date.");
        }

        return auditLogRepository.searchAuditLogs(
                        organizationId,
                        action,
                        entityType,
                        startDate,
                        endDate,
                        pageable)
                .map(AuditLogResponse::new);
    }
}
