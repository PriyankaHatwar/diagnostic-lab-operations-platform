package com.diagnosticlab.iam.service;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDateTime;
import java.util.HexFormat;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mail.MailException;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.diagnosticlab.common.exception.InvalidPasswordResetTokenException;
import com.diagnosticlab.iam.domain.PasswordResetToken;
import com.diagnosticlab.iam.domain.User;
import com.diagnosticlab.iam.dto.PasswordResetResponse;
import com.diagnosticlab.iam.repository.PasswordResetTokenRepository;
import com.diagnosticlab.iam.repository.RefreshTokenRepository;
import com.diagnosticlab.iam.repository.UserRepository;

class PasswordResetServiceTest {

    private UserRepository userRepository;
    private PasswordResetTokenRepository tokenRepository;
    private RefreshTokenRepository refreshTokenRepository;
    private PasswordEncoder passwordEncoder;
    private EmailService emailService;
    private PasswordResetService passwordResetService;

    @BeforeEach
    void setUp() {
        userRepository = mock(UserRepository.class);
        tokenRepository = mock(PasswordResetTokenRepository.class);
        refreshTokenRepository = mock(RefreshTokenRepository.class);
        passwordEncoder = mock(PasswordEncoder.class);
        emailService = mock(EmailService.class);

        passwordResetService = new PasswordResetService(
                userRepository,
                tokenRepository,
                refreshTokenRepository,
                passwordEncoder,
                emailService);
    }

    private User createActiveUser() {
        User user = mock(User.class);

        when(user.getId()).thenReturn(7L);
        when(user.getEmail()).thenReturn("user@example.com");
        when(user.getStatus()).thenReturn("ACTIVE");
        when(user.isEmailVerified()).thenReturn(true);
        when(user.getTokenVersion()).thenReturn(0L);

        return user;
    }

    private PasswordResetToken createValidToken(String rawToken) {
        PasswordResetToken token = new PasswordResetToken();

        token.setId(1L);
        token.setUserId(7L);
        token.setTokenHash(hashToken(rawToken));
        token.setExpiresAt(LocalDateTime.now().plusMinutes(10));

        return token;
    }

    private String hashToken(String rawToken) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");

            byte[] hash = digest.digest(
                    rawToken.getBytes(StandardCharsets.UTF_8));

            return HexFormat.of().formatHex(hash);

        } catch (Exception exception) {
            throw new IllegalStateException(exception);
        }
    }

    private void mockValidResetFlow(
            PasswordResetToken token,
            User user,
            String rawToken) {

        when(tokenRepository.findByTokenHash(hashToken(rawToken)))
                .thenReturn(Optional.of(token));

        when(userRepository.findByIdForUpdate(7L))
                .thenReturn(Optional.of(user));

        when(tokenRepository.findByTokenHashForUpdate(hashToken(rawToken)))
                .thenReturn(Optional.of(token));

        when(tokenRepository
                .findByUserIdAndConsumedAtIsNullAndRevokedAtIsNull(7L))
                .thenReturn(List.of());
    }

    @Test
    void forgotPassword_shouldSendResetEmailForEligibleUser() {
        User user = createActiveUser();

        when(userRepository.findByEmailForUpdate("user@example.com"))
                .thenReturn(Optional.of(user));

        when(tokenRepository.findTopByUserIdOrderByCreatedAtDesc(7L))
                .thenReturn(Optional.empty());

        when(tokenRepository.countByUserIdAndCreatedAtAfter(
                eq(7L), any(LocalDateTime.class)))
                .thenReturn(0L);

        when(tokenRepository
                .findByUserIdAndConsumedAtIsNullAndRevokedAtIsNull(7L))
                .thenReturn(List.of());

        PasswordResetResponse response =
                passwordResetService.forgotPassword("user@example.com");

        assertNotNull(response);

        verify(tokenRepository).saveAndFlush(any(PasswordResetToken.class));

        verify(emailService).sendPasswordResetToken(
                eq("user@example.com"),
                anyString());
    }

    @Test
    void forgotPassword_shouldReturnGenericResponseForUnknownEmail() {
        when(userRepository.findByEmailForUpdate("unknown@example.com"))
                .thenReturn(Optional.empty());

        PasswordResetResponse response =
                passwordResetService.forgotPassword("unknown@example.com");

        assertNotNull(response);

        verify(emailService, never())
                .sendPasswordResetToken(anyString(), anyString());

        verify(tokenRepository, never())
                .saveAndFlush(any(PasswordResetToken.class));
    }

    @Test
    void forgotPassword_shouldNotSendEmailDuringCooldown() {
        User user = createActiveUser();

        PasswordResetToken previousToken = mock(PasswordResetToken.class);

        when(previousToken.getCreatedAt())
                .thenReturn(LocalDateTime.now().minusSeconds(30));

        when(userRepository.findByEmailForUpdate("user@example.com"))
                .thenReturn(Optional.of(user));

        when(tokenRepository.findTopByUserIdOrderByCreatedAtDesc(7L))
                .thenReturn(Optional.of(previousToken));

        PasswordResetResponse response =
                passwordResetService.forgotPassword("user@example.com");

        assertNotNull(response);

        verify(emailService, never())
                .sendPasswordResetToken(anyString(), anyString());

        verify(tokenRepository, never())
                .saveAndFlush(any(PasswordResetToken.class));
    }

    @Test
    void forgotPassword_shouldRevokeTokenWhenEmailDeliveryFails() {
        User user = createActiveUser();

        when(userRepository.findByEmailForUpdate("user@example.com"))
                .thenReturn(Optional.of(user));

        when(tokenRepository.findTopByUserIdOrderByCreatedAtDesc(7L))
                .thenReturn(Optional.empty());

        when(tokenRepository.countByUserIdAndCreatedAtAfter(
                eq(7L), any(LocalDateTime.class)))
                .thenReturn(0L);

        when(tokenRepository
                .findByUserIdAndConsumedAtIsNullAndRevokedAtIsNull(7L))
                .thenReturn(List.of());

        doThrow(new MailException("Email delivery failed.") {})
                .when(emailService)
                .sendPasswordResetToken(eq("user@example.com"), anyString());

        PasswordResetResponse response =
                passwordResetService.forgotPassword("user@example.com");

        assertNotNull(response);

        verify(tokenRepository).saveAndFlush(any(PasswordResetToken.class));

        verify(tokenRepository).save(argThat(token ->
                token.getRevokedAt() != null));
    }

    @Test
    void resetPassword_shouldUpdatePasswordAndInvalidateExistingTokens() {
        String rawToken = "valid-reset-token";

        PasswordResetToken token = createValidToken(rawToken);
        User user = createActiveUser();

        mockValidResetFlow(token, user, rawToken);

        when(passwordEncoder.encode("NewSecurePassword123!"))
                .thenReturn("encoded-password");

        PasswordResetResponse response =
                passwordResetService.resetPassword(
                        rawToken,
                        "NewSecurePassword123!");

        assertNotNull(response);
        assertNotNull(token.getConsumedAt());

        verify(user).setPasswordHash("encoded-password");
        verify(user).setTokenVersion(1L);
        verify(userRepository).save(user);

        verify(tokenRepository).save(token);

        verify(refreshTokenRepository)
                .revokeAllActiveByUserId(eq(7L), any(LocalDateTime.class));
    }

    @Test
    void resetPassword_shouldRejectUnknownToken() {
        when(tokenRepository.findByTokenHash(anyString()))
                .thenReturn(Optional.empty());

        assertThrows(
                InvalidPasswordResetTokenException.class,
                () -> passwordResetService.resetPassword(
                        "unknown-token",
                        "NewSecurePassword123!"));

        verify(userRepository, never()).findByIdForUpdate(any());
    }

    @Test
    void resetPassword_shouldRejectExpiredToken() {
        String rawToken = "expired-reset-token";

        PasswordResetToken token = createValidToken(rawToken);
        token.setExpiresAt(LocalDateTime.now().minusMinutes(1));

        User user = createActiveUser();

        mockValidResetFlow(token, user, rawToken);

        assertThrows(
                InvalidPasswordResetTokenException.class,
                () -> passwordResetService.resetPassword(
                        rawToken,
                        "NewSecurePassword123!"));

        verify(userRepository, never()).save(any(User.class));

        verify(refreshTokenRepository, never())
                .revokeAllActiveByUserId(any(), any());
    }

    @Test
    void resetPassword_shouldRejectConsumedToken() {
        String rawToken = "consumed-reset-token";

        PasswordResetToken token = createValidToken(rawToken);
        token.setConsumedAt(LocalDateTime.now().minusMinutes(1));

        User user = createActiveUser();

        mockValidResetFlow(token, user, rawToken);

        assertThrows(
                InvalidPasswordResetTokenException.class,
                () -> passwordResetService.resetPassword(
                        rawToken,
                        "NewSecurePassword123!"));

        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void resetPassword_shouldRejectRevokedToken() {
        String rawToken = "revoked-reset-token";

        PasswordResetToken token = createValidToken(rawToken);
        token.setRevokedAt(LocalDateTime.now().minusMinutes(1));

        User user = createActiveUser();

        mockValidResetFlow(token, user, rawToken);

        assertThrows(
                InvalidPasswordResetTokenException.class,
                () -> passwordResetService.resetPassword(
                        rawToken,
                        "NewSecurePassword123!"));

        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void resetPassword_shouldRejectInactiveUser() {
        String rawToken = "inactive-user-reset-token";

        PasswordResetToken token = createValidToken(rawToken);
        User user = createActiveUser();

        when(user.getStatus()).thenReturn("SUSPENDED");

        mockValidResetFlow(token, user, rawToken);

        assertThrows(
                InvalidPasswordResetTokenException.class,
                () -> passwordResetService.resetPassword(
                        rawToken,
                        "NewSecurePassword123!"));

        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void resetPassword_shouldRejectUnverifiedUser() {
        String rawToken = "unverified-user-reset-token";

        PasswordResetToken token = createValidToken(rawToken);
        User user = createActiveUser();

        when(user.isEmailVerified()).thenReturn(false);

        mockValidResetFlow(token, user, rawToken);

        assertThrows(
                InvalidPasswordResetTokenException.class,
                () -> passwordResetService.resetPassword(
                        rawToken,
                        "NewSecurePassword123!"));

        verify(userRepository, never()).save(any(User.class));
    }
}