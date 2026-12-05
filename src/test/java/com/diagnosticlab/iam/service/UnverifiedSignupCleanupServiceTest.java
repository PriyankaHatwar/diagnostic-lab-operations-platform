
package com.diagnosticlab.iam.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.diagnosticlab.iam.domain.OrganizationMembership;
import com.diagnosticlab.iam.domain.User;
import com.diagnosticlab.iam.repository.EmailVerificationTokenRepository;
import com.diagnosticlab.iam.repository.OrganizationMembershipRepository;
import com.diagnosticlab.iam.repository.PasswordResetTokenRepository;
import com.diagnosticlab.iam.repository.RefreshTokenRepository;
import com.diagnosticlab.iam.repository.UserRepository;

@ExtendWith(MockitoExtension.class)
class UnverifiedSignupCleanupServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private EmailVerificationTokenRepository emailVerificationTokenRepository;

    @Mock
    private RefreshTokenRepository refreshTokenRepository;

    @Mock
    private PasswordResetTokenRepository passwordResetTokenRepository;

    @Mock
    private OrganizationMembershipRepository membershipRepository;

    @InjectMocks
    private UnverifiedSignupCleanupService cleanupService;

    private User user;

    @BeforeEach
    void setUp() {
        user = mock(User.class);

        lenient().when(user.getId()).thenReturn(10L);
        lenient().when(user.getEmail()).thenReturn("test@example.com");
        lenient().when(user.getExpiredEmail()).thenReturn(null);
        lenient().when(user.getTokenVersion()).thenReturn(0L);
        lenient().when(user.getCreatedAt())
                .thenReturn(LocalDateTime.now().minusHours(25));
        lenient().when(user.isEmailVerified()).thenReturn(false);
        lenient().when(user.getStatus()).thenReturn("ACTIVE");
    }

    private void arrangeExpiredUser() {
        when(userRepository
                .findByEmailVerifiedFalseAndStatusAndCreatedAtBefore(
                        eq("ACTIVE"), any(LocalDateTime.class), any()))
                .thenReturn(List.of(user));

        when(userRepository.findByIdForUpdate(10L))
                .thenReturn(Optional.of(user));
    }

    @Test
    void shouldExpireUnverifiedSignupOlderThan24Hours() {

        arrangeExpiredUser();

        when(membershipRepository.findByUserId(10L))
                .thenReturn(List.of());

        cleanupService.cleanupExpiredSignups();

        verify(user).setExpiredEmail("test@example.com");
        verify(user).setEmail("expired+10@invalid.invalid");
        verify(user).setStatus("EXPIRED");
        verify(user).setTokenVersion(1L);

        verify(userRepository).save(user);

        verify(emailVerificationTokenRepository)
                .invalidateAllActiveTokens(
                        eq(10L), any(LocalDateTime.class));

        verify(refreshTokenRepository)
                .revokeAllActiveByUserId(
                        eq(10L), any(LocalDateTime.class));

        verify(passwordResetTokenRepository)
                .revokeAllActiveTokens(
                        eq(10L), any(LocalDateTime.class));
    }

    @Test
    void shouldNotExpireVerifiedUser() {

        arrangeExpiredUser();

        when(user.isEmailVerified()).thenReturn(true);

        cleanupService.cleanupExpiredSignups();

        verify(userRepository, never()).save(any(User.class));

        verify(emailVerificationTokenRepository, never())
                .invalidateAllActiveTokens(any(), any());

        verify(refreshTokenRepository, never())
                .revokeAllActiveByUserId(any(), any());
    }

    @Test
    void shouldNotExpireSignupYoungerThan24Hours() {

        arrangeExpiredUser();

        when(user.getCreatedAt())
                .thenReturn(LocalDateTime.now().minusHours(2));

        cleanupService.cleanupExpiredSignups();

        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void shouldNotExpireAlreadyExpiredUser() {

        arrangeExpiredUser();

        when(user.getStatus()).thenReturn("EXPIRED");

        cleanupService.cleanupExpiredSignups();

        verify(userRepository, never()).save(any(User.class));

        verify(passwordResetTokenRepository, never())
                .revokeAllActiveTokens(any(), any());
    }

    @Test
    void shouldExpireAllOrganizationMemberships() {

        arrangeExpiredUser();

        OrganizationMembership membership1 =
                new OrganizationMembership();
        membership1.setOrganizationId(100L);
        membership1.setUserId(10L);

        OrganizationMembership membership2 =
                new OrganizationMembership();
        membership2.setOrganizationId(200L);
        membership2.setUserId(10L);

        List<OrganizationMembership> memberships =
                List.of(membership1, membership2);

        when(membershipRepository.findByUserId(10L))
                .thenReturn(memberships);

        cleanupService.cleanupExpiredSignups();

        assertEquals("EXPIRED", membership1.getStatus());
        assertEquals("EXPIRED", membership2.getStatus());

        verify(membershipRepository).saveAll(memberships);
    }
}
