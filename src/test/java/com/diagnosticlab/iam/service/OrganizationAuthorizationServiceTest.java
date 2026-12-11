
package com.diagnosticlab.iam.service;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

import java.util.Optional;
import java.util.List;

import com.diagnosticlab.common.exception.OrganizationAccessDeniedException;
import com.diagnosticlab.iam.domain.OrganizationMembership;
import com.diagnosticlab.iam.domain.Role;
import com.diagnosticlab.iam.repository.MembershipRoleRepository;
import com.diagnosticlab.iam.repository.OrganizationMembershipRepository;
import com.diagnosticlab.iam.repository.RoleRepository;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class OrganizationAuthorizationServiceTest {

    @Mock
    private OrganizationMembershipRepository membershipRepository;

    @Mock
    private MembershipRoleRepository membershipRoleRepository;

    @Mock
    private RoleRepository roleRepository;

    @InjectMocks
    private OrganizationAuthorizationService authorizationService;

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    private void setAuthenticatedUser() {

        Jwt jwt = Jwt.withTokenValue("test-token")
                .header("alg", "HS256")
                .subject("1")
                .claim("email", "owner@example.com")
                .build();

        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(
                        jwt, "N/A", List.of()));
    }

    @Test
    void verifyOrganizationAdmin_shouldAllowActiveAdminMember() {

        Long organizationId = 10L;

        setAuthenticatedUser();

        OrganizationMembership membership =
                new OrganizationMembership();

        ReflectionTestUtils.setField(membership, "id", 100L);

        when(membershipRepository
                .findByOrganizationIdAndUserIdAndStatus(
                        organizationId, 1L, "ACTIVE"))
                .thenReturn(Optional.of(membership));

        Role adminRole = new Role();
        ReflectionTestUtils.setField(adminRole, "id", 1L);

        when(roleRepository.findByName("ORGANIZATION_ADMIN"))
                .thenReturn(Optional.of(adminRole));

        when(membershipRoleRepository
                .existsByMembershipIdAndRoleId(100L, 1L))
                .thenReturn(true);

        assertDoesNotThrow(
                () -> authorizationService.verifyOrganizationAdmin(
                        organizationId));
    }

    @Test
    void verifyOrganizationAdmin_shouldRejectInactiveMembership() {

        Long organizationId = 10L;

        setAuthenticatedUser();

        when(membershipRepository
                .findByOrganizationIdAndUserIdAndStatus(
                        organizationId, 1L, "ACTIVE"))
                .thenReturn(Optional.empty());

        assertThrows(
                OrganizationAccessDeniedException.class,
                () -> authorizationService.verifyOrganizationAdmin(
                        organizationId));

        verifyNoInteractions(roleRepository, membershipRoleRepository);
    }

    @Test
    void verifyOrganizationAdmin_shouldRejectMemberWithoutAdminRole() {

        Long organizationId = 10L;

        setAuthenticatedUser();

        OrganizationMembership membership =
                new OrganizationMembership();

        ReflectionTestUtils.setField(membership, "id", 100L);

        when(membershipRepository
                .findByOrganizationIdAndUserIdAndStatus(
                        organizationId, 1L, "ACTIVE"))
                .thenReturn(Optional.of(membership));

        Role adminRole = new Role();
        ReflectionTestUtils.setField(adminRole, "id", 1L);

        when(roleRepository.findByName("ORGANIZATION_ADMIN"))
                .thenReturn(Optional.of(adminRole));

        when(membershipRoleRepository
                .existsByMembershipIdAndRoleId(100L, 1L))
                .thenReturn(false);

        assertThrows(
                OrganizationAccessDeniedException.class,
                () -> authorizationService.verifyOrganizationAdmin(
                        organizationId));
    }

    @Test
    void verifyOrganizationAdmin_shouldRejectUnauthenticatedUser() {

        Long organizationId = 10L;

        SecurityContextHolder.clearContext();

        assertThrows(
                OrganizationAccessDeniedException.class,
                () -> authorizationService.verifyOrganizationAdmin(
                        organizationId));

        verifyNoInteractions(
                membershipRepository,
                roleRepository,
                membershipRoleRepository);
    }
}
