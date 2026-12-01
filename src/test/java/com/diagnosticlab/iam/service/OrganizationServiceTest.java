
package com.diagnosticlab.iam.service;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import com.diagnosticlab.common.exception.OrganizationNotFoundException;
import java.util.List;
import java.util.Optional;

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
import com.diagnosticlab.common.exception.OrganizationNotFoundException;
import com.diagnosticlab.common.exception.DuplicateOrganizationCodeException;
import com.diagnosticlab.common.exception.OrganizationAccessDeniedException;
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

@ExtendWith(MockitoExtension.class)
class OrganizationServiceTest {

    @Mock
    private OrganizationRepository organizationRepository;

    @Mock
    private OrganizationMembershipRepository membershipRepository;

    @Mock
    private MembershipRoleRepository membershipRoleRepository;

    @Mock
    private RoleRepository roleRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private OrganizationService organizationService;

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

    private void mockActiveOrganizationAdmin(Long organizationId) {
        OrganizationMembership membership = new OrganizationMembership();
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
    }

    @Test
    void createOrganization_shouldSaveOrganizationAndAssignAdminRole() {

        setAuthenticatedUser();

        User user = new User();
        ReflectionTestUtils.setField(user, "emailVerified", true);

        when(userRepository.findById(1L))
                .thenReturn(Optional.of(user));

        when(organizationRepository.existsByCode("LAB001"))
                .thenReturn(false);

        Role adminRole = new Role();
        ReflectionTestUtils.setField(adminRole, "id", 1L);

        when(roleRepository.findByName("ORGANIZATION_ADMIN"))
                .thenReturn(Optional.of(adminRole));

        Organization organization = new Organization();
        organization.setName("Test Diagnostic Lab");
        organization.setCode("LAB001");
        organization.setEmail("lab@example.com");
        organization.setPhone("9876543210");

        ReflectionTestUtils.setField(organization, "id", 100L);

        when(organizationRepository.save(organization))
                .thenReturn(organization);

        OrganizationMembership savedMembership =
                new OrganizationMembership();

        ReflectionTestUtils.setField(savedMembership, "id", 200L);

        when(membershipRepository.save(any(OrganizationMembership.class)))
                .thenReturn(savedMembership);

        Organization result =
                organizationService.createOrganization(organization);

        assertSame(organization, result);

        verify(organizationRepository).save(organization);
        verify(membershipRepository).save(any(OrganizationMembership.class));
        verify(membershipRoleRepository).save(any(MembershipRole.class));
    }

    @Test
    void createOrganization_shouldFailWhenEmailIsNotVerified() {

        setAuthenticatedUser();

        User user = new User();
        ReflectionTestUtils.setField(user, "emailVerified", false);

        when(userRepository.findById(1L))
                .thenReturn(Optional.of(user));

        Organization organization = new Organization();
        organization.setName("Test Diagnostic Lab");
        organization.setCode("LAB002");

        assertThrows(
                IllegalStateException.class,
                () -> organizationService.createOrganization(organization));

        verify(organizationRepository, never()).save(any(Organization.class));
        verify(membershipRepository, never()).save(any(OrganizationMembership.class));
        verify(membershipRoleRepository, never()).save(any(MembershipRole.class));
    }

    @Test
    void createOrganization_shouldFailWhenOrganizationCodeAlreadyExists() {

        setAuthenticatedUser();

        User user = new User();
        ReflectionTestUtils.setField(user, "emailVerified", true);

        when(userRepository.findById(1L))
                .thenReturn(Optional.of(user));

        when(organizationRepository.existsByCode("LAB001"))
                .thenReturn(true);

        Organization organization = new Organization();
        organization.setName("Another Diagnostic Lab");
        organization.setCode("LAB001");

        assertThrows(
                DuplicateOrganizationCodeException.class,
                () -> organizationService.createOrganization(organization));

        verify(organizationRepository, never()).save(any(Organization.class));
        verify(membershipRepository, never()).save(any(OrganizationMembership.class));
        verify(membershipRoleRepository, never()).save(any(MembershipRole.class));
    }

    @Test
    void createOrganization_shouldFailWhenAuthenticatedUserDoesNotExist() {

        setAuthenticatedUser();

        when(userRepository.findById(1L))
                .thenReturn(Optional.empty());

        Organization organization = new Organization();
        organization.setName("Test Diagnostic Lab");
        organization.setCode("LAB003");

        assertThrows(
                IllegalStateException.class,
                () -> organizationService.createOrganization(organization));

        verify(organizationRepository, never()).save(any(Organization.class));
        verify(membershipRepository, never()).save(any(OrganizationMembership.class));
        verify(membershipRoleRepository, never()).save(any(MembershipRole.class));
    }

    @Test
    void createOrganization_shouldFailWhenAdminRoleIsNotConfigured() {

        setAuthenticatedUser();

        User user = new User();
        ReflectionTestUtils.setField(user, "emailVerified", true);

        when(userRepository.findById(1L))
                .thenReturn(Optional.of(user));

        when(organizationRepository.existsByCode("LAB004"))
                .thenReturn(false);

        when(roleRepository.findByName("ORGANIZATION_ADMIN"))
                .thenReturn(Optional.empty());

        Organization organization = new Organization();
        organization.setName("Test Diagnostic Lab");
        organization.setCode("LAB004");

        assertThrows(
                IllegalStateException.class,
                () -> organizationService.createOrganization(organization));

        verify(organizationRepository, never()).save(any(Organization.class));
        verify(membershipRepository, never()).save(any(OrganizationMembership.class));
        verify(membershipRoleRepository, never()).save(any(MembershipRole.class));
    }

    @Test
    void createOrganization_shouldAssignCorrectMembershipAndAdminRole() {

        setAuthenticatedUser();

        User user = new User();
        ReflectionTestUtils.setField(user, "emailVerified", true);

        when(userRepository.findById(1L))
                .thenReturn(Optional.of(user));

        when(organizationRepository.existsByCode("LAB005"))
                .thenReturn(false);

        Role adminRole = new Role();
        ReflectionTestUtils.setField(adminRole, "id", 10L);

        when(roleRepository.findByName("ORGANIZATION_ADMIN"))
                .thenReturn(Optional.of(adminRole));

        Organization organization = new Organization();
        organization.setName("Test Diagnostic Lab");
        organization.setCode("LAB005");

        ReflectionTestUtils.setField(organization, "id", 100L);

        when(organizationRepository.save(organization))
                .thenReturn(organization);

        when(membershipRepository.save(any(OrganizationMembership.class)))
                .thenAnswer(invocation -> {
                    OrganizationMembership membership = invocation.getArgument(0);
                    ReflectionTestUtils.setField(membership, "id", 200L);
                    return membership;
                });

        organizationService.createOrganization(organization);

        verify(membershipRepository).save(argThat(membership ->
                membership.getOrganizationId().equals(100L)
                && membership.getUserId().equals(1L)
                && membership.getStatus().equals("ACTIVE")));

        verify(membershipRoleRepository).save(argThat(membershipRole ->
                membershipRole.getMembershipId().equals(200L)
                && membershipRole.getRoleId().equals(10L)));
    }

    @Test
    void verifyOrganizationAdmin_shouldAllowActiveAdminMember() {

        Long organizationId = 10L;

        setAuthenticatedUser();
        mockActiveOrganizationAdmin(organizationId);

        assertDoesNotThrow(
                () -> organizationService.verifyOrganizationAdmin(organizationId));
    }

    @Test
    void verifyOrganizationAdmin_shouldRejectMemberWithoutAdminRole() {

        Long organizationId = 10L;

        setAuthenticatedUser();

        OrganizationMembership membership = new OrganizationMembership();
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
                () -> organizationService.verifyOrganizationAdmin(organizationId));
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
                () -> organizationService.verifyOrganizationAdmin(organizationId));

        verifyNoInteractions(roleRepository, membershipRoleRepository);
    }

    @Test
    void verifyOrganizationAdmin_shouldRejectUserFromAnotherOrganization() {

        Long requestedOrganizationId = 20L;

        setAuthenticatedUser();

        when(membershipRepository
                .findByOrganizationIdAndUserIdAndStatus(
                        requestedOrganizationId, 1L, "ACTIVE"))
                .thenReturn(Optional.empty());

        assertThrows(
                OrganizationAccessDeniedException.class,
                () -> organizationService.verifyOrganizationAdmin(
                        requestedOrganizationId));

        verifyNoInteractions(roleRepository, membershipRoleRepository);
    }

    @Test
    void updateOrganization_shouldUpdateOrganizationSuccessfully() {

        Long organizationId = 10L;

        setAuthenticatedUser();
        mockActiveOrganizationAdmin(organizationId);

        Organization existingOrganization = new Organization();
        existingOrganization.setName("Old Lab Name");
        existingOrganization.setEmail("old@example.com");
        existingOrganization.setPhone("1111111111");

        UpdateOrganizationRequest request = new UpdateOrganizationRequest();
        request.setName("Updated Diagnostic Lab");
        request.setEmail("updated@example.com");
        request.setPhone("9876543210");

        when(organizationRepository.findById(organizationId))
                .thenReturn(Optional.of(existingOrganization));

        when(organizationRepository.save(existingOrganization))
                .thenReturn(existingOrganization);

        Organization result = organizationService.updateOrganization(
                organizationId, request);

        assertSame(existingOrganization, result);
        assertEquals("Updated Diagnostic Lab", result.getName());
        assertEquals("updated@example.com", result.getEmail());
        assertEquals("9876543210", result.getPhone());

        verify(organizationRepository).findById(organizationId);
        verify(organizationRepository).save(existingOrganization);
    }
    
    @Test
    void updateOrganization_shouldThrowExceptionWhenOrganizationNotFound() {

        Long organizationId = 999L;

        setAuthenticatedUser();
        mockActiveOrganizationAdmin(organizationId);

        UpdateOrganizationRequest request = new UpdateOrganizationRequest();
        request.setName("Updated Diagnostic Lab");
        request.setEmail("updated@example.com");
        request.setPhone("9876543210");

        when(organizationRepository.findById(organizationId))
                .thenReturn(Optional.empty());

        assertThrows(
                OrganizationNotFoundException.class,
                () -> organizationService.updateOrganization(
                        organizationId, request));

        verify(organizationRepository).findById(organizationId);
        verify(organizationRepository, never())
                .save(any(Organization.class));
    }
    @Test
    void updateOrganization_shouldRejectUnauthorizedUser() {

        Long organizationId = 10L;

        setAuthenticatedUser();

        when(membershipRepository
                .findByOrganizationIdAndUserIdAndStatus(
                        organizationId, 1L, "ACTIVE"))
                .thenReturn(Optional.empty());

        UpdateOrganizationRequest request = new UpdateOrganizationRequest();
        request.setName("Unauthorized Update");
        request.setEmail("test@example.com");
        request.setPhone("9876543210");

        assertThrows(
                OrganizationAccessDeniedException.class,
                () -> organizationService.updateOrganization(
                        organizationId, request));

        verify(organizationRepository, never())
                .findById(organizationId);

        verify(organizationRepository, never())
                .save(any(Organization.class));
    }
    @Test
    void updateOrganization_shouldRejectRequestWithoutAuthentication() {

        Long organizationId = 10L;

        UpdateOrganizationRequest request = new UpdateOrganizationRequest();
        request.setName("Updated Lab");
        request.setEmail("updated@example.com");
        request.setPhone("9876543210");

        SecurityContextHolder.clearContext();

        assertThrows(
                OrganizationAccessDeniedException.class,
                () -> organizationService.updateOrganization(
                        organizationId, request));

        verifyNoInteractions(organizationRepository);
        verifyNoInteractions(membershipRepository);
    }

@Test
void getOrganization_shouldThrowExceptionWhenOrganizationNotFound() {

    Long organizationId = 999L;

    setAuthenticatedUser();
    mockActiveOrganizationAdmin(organizationId);

    when(organizationRepository.findById(organizationId))
            .thenReturn(Optional.empty());

    assertThrows(
            OrganizationNotFoundException.class,
            () -> organizationService.getOrganization(organizationId));

    verify(organizationRepository).findById(organizationId);
}

}

