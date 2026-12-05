
package com.diagnosticlab.iam.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageRequest;

import com.diagnosticlab.iam.domain.RefreshToken;
import com.diagnosticlab.iam.repository.RefreshTokenRepository;

class RefreshTokenCleanupServiceTest {

    private RefreshTokenRepository refreshTokenRepository;
    private RefreshTokenCleanupService cleanupService;

    @BeforeEach
    void setUp() {
        refreshTokenRepository = mock(RefreshTokenRepository.class);
        cleanupService = new RefreshTokenCleanupService(refreshTokenRepository);
    }

    @Test
    void deleteExpiredRefreshTokens_shouldStopWhenNoExpiredTokensExist() {

        when(refreshTokenRepository.findExpiredTokensWithoutPredecessor(
                any(LocalDateTime.class), any(PageRequest.class)))
                .thenReturn(List.of());

        cleanupService.deleteExpiredRefreshTokens();

        verify(refreshTokenRepository, times(1))
                .findExpiredTokensWithoutPredecessor(
                        any(LocalDateTime.class), any(PageRequest.class));

        verify(refreshTokenRepository, never()).delete(any(RefreshToken.class));
    }

    @Test
    void deleteExpiredRefreshTokens_shouldDeleteEligibleTokens() {

        RefreshToken firstToken = new RefreshToken();
        RefreshToken secondToken = new RefreshToken();

        when(refreshTokenRepository.findExpiredTokensWithoutPredecessor(
                any(LocalDateTime.class), any(PageRequest.class)))
                .thenReturn(
                        List.of(firstToken),
                        List.of(secondToken),
                        List.of());

        cleanupService.deleteExpiredRefreshTokens();

        verify(refreshTokenRepository).delete(firstToken);
        verify(refreshTokenRepository).delete(secondToken);

        verify(refreshTokenRepository, times(2)).flush();
    }
    @Test
    void deleteExpiredRefreshTokens_shouldStopAfter500Deletions() {

        RefreshToken token = new RefreshToken();

        when(refreshTokenRepository.findExpiredTokensWithoutPredecessor(
                any(LocalDateTime.class), any(PageRequest.class)))
                .thenReturn(List.of(token));

        cleanupService.deleteExpiredRefreshTokens();

        verify(refreshTokenRepository, times(500))
                .delete(any(RefreshToken.class));

        verify(refreshTokenRepository, times(500)).flush();

        verify(refreshTokenRepository, times(500))
                .findExpiredTokensWithoutPredecessor(
                        any(LocalDateTime.class), any(PageRequest.class));
    }
}
