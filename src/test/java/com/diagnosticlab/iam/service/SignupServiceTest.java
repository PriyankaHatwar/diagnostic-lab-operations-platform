
package com.diagnosticlab.iam.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.diagnosticlab.iam.domain.MembershipRole;
import com.diagnosticlab.iam.domain.Organization;
import com.diagnosticlab.iam.domain.OrganizationMembership;
import com.diagnosticlab.iam.domain.Role;
import com.diagnosticlab.iam.domain.User;
import com.diagnosticlab.iam.dto.SignupRequest;
import com.diagnosticlab.iam.dto.SignupResponse;
import com.diagnosticlab.iam.repository.EmailVerificationTokenRepository;
import com.diagnosticlab.iam.repository.MembershipRoleRepository;
import com.diagnosticlab.iam.repository.OrganizationMembershipRepository;
import com.diagnosticlab.iam.repository.OrganizationRepository;
import com.diagnosticlab.iam.repository.RoleRepository;
import com.diagnosticlab.iam.repository.UserRepository;

@ExtendWith(MockitoExtension.class)
class SignupServiceTest {

    @Mock
    private OrganizationRepository organizationRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private OrganizationMembershipRepository membershipRepository;

    @Mock
    private RoleRepository roleRepository;

    @Mock
    private MembershipRoleRepository membershipRoleRepository;

    @Mock
    private EmailVerificationTokenRepository emailVerificationTokenRepository;

    @Mock
    private org.springframework.security.crypto.password.PasswordEncoder passwordEncoder;

    @Mock
    private OtpGenerator otpGenerator;

    @Mock
    private OtpHashService otpHashService;

    @Mock
    private EmailService emailService;

    @InjectMocks
    private SignupService signupService;

    private SignupRequest request;

    @BeforeEach
    void setUp() {
        request = new SignupRequest();
        request.setOrganizationName("Test Diagnostic Lab");
        request.setAdminName("Test Admin");
        request.setEmail(" Test@Example.com ");
        request.setPassword("StrongPassword@123");
    }

    @Test
    void shouldAllowFreshSignupWhenOriginalEmailIsAvailableAfterExpiry() {

        // Original email is no longer present in users.email.
        when(userRepository.existsByEmail("test@example.com"))
                .thenReturn(false);

        Role adminRole = org.mockito.Mockito.mock(Role.class);
        when(adminRole.getId()).thenReturn(1L);

        when(roleRepository.findByName("ORGANIZATION_ADMIN"))
                .thenReturn(Optional.of(adminRole));

        when(organizationRepository.save(any(Organization.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        when(userRepository.save(any(User.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        when(membershipRepository.save(any(OrganizationMembership.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        when(passwordEncoder.encode("StrongPassword@123"))
                .thenReturn("encoded-password");

        when(otpGenerator.generateOtp()).thenReturn("123456");

        when(otpHashService.hashOtp("123456"))
                .thenReturn("hashed-otp");

        // Execute signup.
        SignupResponse response = signupService.signup(request);

        // Signup should complete successfully.
        assertNotNull(response);

        // Verify that the normalized original email was checked.
        verify(userRepository).existsByEmail("test@example.com");

        // Verify that a fresh user is created with the original email.
        ArgumentCaptor<User> userCaptor =
                ArgumentCaptor.forClass(User.class);

        verify(userRepository).save(userCaptor.capture());

        assertEquals("test@example.com",
                userCaptor.getValue().getEmail());

        assertEquals("ACTIVE", userCaptor.getValue().getStatus());
        assertEquals(false, userCaptor.getValue().isEmailVerified());

        // Verify organization and membership creation.
        verify(organizationRepository).save(any(Organization.class));
        verify(membershipRepository).save(any(OrganizationMembership.class));
        verify(membershipRoleRepository).save(any(MembershipRole.class));

        // Verify OTP creation and email delivery.
        verify(emailVerificationTokenRepository)
                .save(any(com.diagnosticlab.iam.domain.EmailVerificationToken.class));

        verify(emailService)
                .sendVerificationOtp("test@example.com", "123456");
    }
}
