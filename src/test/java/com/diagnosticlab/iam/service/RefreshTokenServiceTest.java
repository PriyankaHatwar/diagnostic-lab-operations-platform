
package com.diagnosticlab.iam.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

import java.time.LocalDateTime;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.diagnosticlab.common.exception.InvalidRefreshTokenException;
import com.diagnosticlab.iam.domain.RefreshToken;
import com.diagnosticlab.iam.domain.User;
import com.diagnosticlab.iam.dto.RefreshResponse;
import com.diagnosticlab.iam.repository.RefreshTokenRepository;
import com.diagnosticlab.iam.repository.UserRepository;

class RefreshTokenServiceTest {

    private RefreshTokenRepository refreshTokenRepository;
    private UserRepository userRepository;
    private JwtService jwtService;
    private RefreshTokenService refreshTokenService;

    @BeforeEach
    void setUp() {
        refreshTokenRepository = mock(RefreshTokenRepository.class);
        userRepository = mock(UserRepository.class);
        jwtService = mock(JwtService.class);

        refreshTokenService = new RefreshTokenService(
                refreshTokenRepository,
                userRepository,
                jwtService,
                2592000000L);
    }

    private RefreshToken createValidRefreshToken() {
        RefreshToken token = new RefreshToken();
        token.setId(1L);
        token.setUserId(7L);
        token.setTokenHash("existing-token-hash");
        token.setExpiresAt(LocalDateTime.now().plusDays(1));
        return token;
    }

    private User createActiveUser() {
        User user = mock(User.class);
        when(user.getId()).thenReturn(7L);
        when(user.getEmail()).thenReturn("user@example.com");
        when(user.getStatus()).thenReturn("ACTIVE");
        when(user.getTokenVersion()).thenReturn(0L);
        return user;
    }

    @Test
    void refreshAccessToken_shouldRotateTokenSuccessfully() {
        RefreshToken oldToken = createValidRefreshToken();
        User user = createActiveUser();

        when(refreshTokenRepository.findByTokenHashForUpdate(anyString()))
                .thenReturn(Optional.of(oldToken));

        when(userRepository.findById(7L))
                .thenReturn(Optional.of(user));

        when(refreshTokenRepository.saveAndFlush(any(RefreshToken.class)))
                .thenAnswer(invocation -> {
                    RefreshToken newToken = invocation.getArgument(0);
                    newToken.setId(2L);
                    return newToken;
                });

        when(jwtService.generateAccessToken(7L, "user@example.com", 0L))
                .thenReturn("new-access-token");

        RefreshResponse response =
                refreshTokenService.refreshAccessToken("old-raw-token");

        assertNotNull(response);
        assertNotNull(oldToken.getRevokedAt());
        assertEquals(2L, oldToken.getReplacedByTokenId());

        verify(refreshTokenRepository).saveAndFlush(any(RefreshToken.class));
        verify(refreshTokenRepository).save(oldToken);
        verify(jwtService).generateAccessToken(7L, "user@example.com", 0L);
    }

    @Test
    void refreshAccessToken_shouldRejectExpiredToken() {
        RefreshToken token = createValidRefreshToken();
        token.setExpiresAt(LocalDateTime.now().minusMinutes(1));

        when(refreshTokenRepository.findByTokenHashForUpdate(anyString()))
                .thenReturn(Optional.of(token));

        assertThrows(
                InvalidRefreshTokenException.class,
                () -> refreshTokenService.refreshAccessToken("expired-token"));

        verify(userRepository, never()).findById(any());
        verify(refreshTokenRepository, never())
                .saveAndFlush(any(RefreshToken.class));
    }

    @Test
    void refreshAccessToken_shouldRejectRevokedToken() {
        RefreshToken token = createValidRefreshToken();
        token.setRevokedAt(LocalDateTime.now().minusMinutes(1));

        when(refreshTokenRepository.findByTokenHashForUpdate(anyString()))
                .thenReturn(Optional.of(token));

        assertThrows(
                InvalidRefreshTokenException.class,
                () -> refreshTokenService.refreshAccessToken("revoked-token"));

        verify(userRepository, never()).findById(any());
        verify(refreshTokenRepository, never())
                .saveAndFlush(any(RefreshToken.class));
    }

    @Test
    void refreshAccessToken_shouldRejectInactiveUser() {
        RefreshToken token = createValidRefreshToken();

        User user = mock(User.class);
        when(user.getStatus()).thenReturn("SUSPENDED");

        when(refreshTokenRepository.findByTokenHashForUpdate(anyString()))
                .thenReturn(Optional.of(token));

        when(userRepository.findById(7L))
                .thenReturn(Optional.of(user));

        assertThrows(
                InvalidRefreshTokenException.class,
                () -> refreshTokenService.refreshAccessToken("valid-token"));

        verify(refreshTokenRepository, never())
                .saveAndFlush(any(RefreshToken.class));
    }

    @Test
    void refreshAccessToken_shouldRejectUnknownToken() {
        when(refreshTokenRepository.findByTokenHashForUpdate(anyString()))
                .thenReturn(Optional.empty());

        assertThrows(
                InvalidRefreshTokenException.class,
                () -> refreshTokenService.refreshAccessToken("unknown-token"));

        verify(userRepository, never()).findById(any());
    }

    @Test
    void revokeRefreshToken_shouldRevokeExistingToken() {
        RefreshToken token = createValidRefreshToken();

        when(refreshTokenRepository.findByTokenHash(anyString()))
                .thenReturn(Optional.of(token));

        refreshTokenService.revokeRefreshToken("valid-token");

        assertNotNull(token.getRevokedAt());
        verify(refreshTokenRepository).save(token);
    }

    @Test
    void revokeRefreshToken_shouldNotFailForUnknownToken() {
        when(refreshTokenRepository.findByTokenHash(anyString()))
                .thenReturn(Optional.empty());

        refreshTokenService.revokeRefreshToken("unknown-token");

        verify(refreshTokenRepository, never())
                .save(any(RefreshToken.class));
    }
}
