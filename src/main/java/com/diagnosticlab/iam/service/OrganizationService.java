
package com.diagnosticlab.iam.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.diagnosticlab.audit.service.AuditService;
import com.diagnosticlab.common.exception.DuplicateOrganizationCodeException;
import com.diagnosticlab.common.exception.OrganizationAccessDeniedException;
import com.diagnosticlab.common.exception.OrganizationNotFoundException;
import com.diagnosticlab.iam.domain.MembershipRole;
import com.diagnosticlab.iam.domain.Organization;
import com.diagnosticlab.iam.domain.OrganizationMembership;
import com.diagnosticlab.iam.domain.Role;
import com.diagnosticlab.iam.domain.User;
import com.diagnosticlab.iam.dto.UpdateOrganizationRequest;
import com.diagnosticlab.iam.repository.MembershipRoleRepository;
import com.diagnosticlab.iam.repository.OrganizationMembershipRepository;
import com.diagnosticlab.iam.repository.OrganizationRepository;
import com.diagnosticlab.iam.repository.RoleRepository;
import com.diagnosticlab.iam.repository.UserRepository;

@Service
public class OrganizationService {

    private final OrganizationRepository organizationRepository;
    private final OrganizationMembershipRepository membershipRepository;
    private final MembershipRoleRepository membershipRoleRepository;
    private final RoleRepository roleRepository;
    private final UserRepository userRepository;
    private final AuditService auditService;
    private final ObjectMapper objectMapper;
    private final OrganizationAuthorizationService authorizationService;

    public OrganizationService(
            OrganizationRepository organizationRepository,
            OrganizationMembershipRepository membershipRepository,
            MembershipRoleRepository membershipRoleRepository,
            RoleRepository roleRepository,
            UserRepository userRepository,
            AuditService auditService,
            ObjectMapper objectMapper,
            OrganizationAuthorizationService authorizationService) {

        this.organizationRepository = organizationRepository;
        this.membershipRepository = membershipRepository;
        this.membershipRoleRepository = membershipRoleRepository;
        this.roleRepository = roleRepository;
        this.userRepository = userRepository;
        this.auditService = auditService;
        this.objectMapper = objectMapper;
        this.authorizationService = authorizationService;
    }

    @Transactional
    public Organization createOrganization(Organization organization) {

        Long userId = getAuthenticatedUserId();

        User user = userRepository.findById(userId)
                .orElseThrow(() ->
                        new IllegalStateException("Authenticated user not found."));

        if (!user.isEmailVerified()) {
            throw new IllegalStateException(
                    "Email verification is required before creating an organization.");
        }

        if (organizationRepository.existsByCode(organization.getCode())) {
            throw new DuplicateOrganizationCodeException(
                    "Organization code already exists.");
        }

        Role adminRole = roleRepository.findByName("ORGANIZATION_ADMIN")
                .orElseThrow(() ->
                        new IllegalStateException(
                                "ORGANIZATION_ADMIN role is not configured."));

        Organization savedOrganization =
                organizationRepository.save(organization);

        OrganizationMembership membership = new OrganizationMembership();
        membership.setOrganizationId(savedOrganization.getId());
        membership.setUserId(userId);
        membership.setStatus("ACTIVE");

        OrganizationMembership savedMembership =
                membershipRepository.save(membership);

        MembershipRole membershipRole = new MembershipRole();
        membershipRole.setMembershipId(savedMembership.getId());
        membershipRole.setRoleId(adminRole.getId());

        membershipRoleRepository.save(membershipRole);

        ObjectNode newValues = objectMapper.createObjectNode();
        newValues.put("name", savedOrganization.getName());

        auditService.record(
                savedOrganization.getId(),
                "ORGANIZATION_CREATED",
                "ORGANIZATION",
                savedOrganization.getId(),
                null,
                newValues,
                null);

        return savedOrganization;
    }

    @Transactional(readOnly = true)
    public Organization getOrganization(Long organizationId) {

        verifyOrganizationAdmin(organizationId);

        return organizationRepository.findById(organizationId)
                .orElseThrow(() ->
                        new OrganizationNotFoundException(
                                "Organization not found."));
    }

    @Transactional
    public Organization updateOrganization(
            Long organizationId,
            UpdateOrganizationRequest request) {

        verifyOrganizationAdmin(organizationId);

        Organization organization = organizationRepository
                .findById(organizationId)
                .orElseThrow(() ->
                        new OrganizationNotFoundException(
                                "Organization not found."));

        String oldName = organization.getName();

        organization.setName(request.getName());
        organization.setEmail(request.getEmail());
        organization.setPhone(request.getPhone());

        Organization savedOrganization =
                organizationRepository.save(organization);

        ObjectNode oldValues = objectMapper.createObjectNode();
        oldValues.put("name", oldName);

        ObjectNode newValues = objectMapper.createObjectNode();
        newValues.put("name", savedOrganization.getName());

        auditService.record(
                organizationId,
                "ORGANIZATION_UPDATED",
                "ORGANIZATION",
                savedOrganization.getId(),
                oldValues,
                newValues,
                null);

        return savedOrganization;
    }

    @Transactional(readOnly = true)
    public Long getActiveMembershipId(Long organizationId) {
        return getActiveMembership(organizationId).getId();
    }

    public void verifyOrganizationAdmin(Long organizationId) {
        authorizationService.verifyOrganizationAdmin(organizationId);
    }

    private OrganizationMembership getActiveMembership(
            Long organizationId) {

        Long userId = getAuthenticatedUserId();

        return membershipRepository
                .findByOrganizationIdAndUserIdAndStatus(
                        organizationId,
                        userId,
                        "ACTIVE")
                .orElseThrow(() ->
                        new OrganizationAccessDeniedException(
                                "You do not have access to this organization."));
    }

    private Long getAuthenticatedUserId() {

        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null
                || !(authentication.getPrincipal() instanceof Jwt)) {
            throw new OrganizationAccessDeniedException(
                    "Authentication is required.");
        }

        Jwt jwt = (Jwt) authentication.getPrincipal();

        return Long.valueOf(jwt.getSubject());
    }
}
