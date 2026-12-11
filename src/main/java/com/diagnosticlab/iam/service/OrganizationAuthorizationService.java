
package com.diagnosticlab.iam.service;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.diagnosticlab.common.exception.OrganizationAccessDeniedException;
import com.diagnosticlab.iam.domain.OrganizationMembership;
import com.diagnosticlab.iam.domain.Role;
import com.diagnosticlab.iam.repository.MembershipRoleRepository;
import com.diagnosticlab.iam.repository.OrganizationMembershipRepository;
import com.diagnosticlab.iam.repository.RoleRepository;

@Service
public class OrganizationAuthorizationService {

    private final OrganizationMembershipRepository membershipRepository;
    private final MembershipRoleRepository membershipRoleRepository;
    private final RoleRepository roleRepository;

    public OrganizationAuthorizationService(
            OrganizationMembershipRepository membershipRepository,
            MembershipRoleRepository membershipRoleRepository,
            RoleRepository roleRepository) {

        this.membershipRepository = membershipRepository;
        this.membershipRoleRepository = membershipRoleRepository;
        this.roleRepository = roleRepository;
    }

    @Transactional(readOnly = true)
    public void verifyOrganizationAdmin(Long organizationId) {

        Long userId = getAuthenticatedUserId();

        OrganizationMembership membership = membershipRepository
                .findByOrganizationIdAndUserIdAndStatus(
                        organizationId,
                        userId,
                        "ACTIVE")
                .orElseThrow(() ->
                        new OrganizationAccessDeniedException(
                                "You do not have access to this organization."));

        Role adminRole = roleRepository.findByName("ORGANIZATION_ADMIN")
                .orElseThrow(() ->
                        new OrganizationAccessDeniedException(
                                "Organization admin access is required."));

        boolean hasAdminRole =
                membershipRoleRepository.existsByMembershipIdAndRoleId(
                        membership.getId(),
                        adminRole.getId());

        if (!hasAdminRole) {
            throw new OrganizationAccessDeniedException(
                    "Organization admin access is required.");
        }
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
