
package com.diagnosticlab.iam.service;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.diagnosticlab.iam.domain.RefreshToken;
import com.diagnosticlab.iam.repository.RefreshTokenRepository;

@Service
public class RefreshTokenCleanupService {

    private final RefreshTokenRepository refreshTokenRepository;

    public RefreshTokenCleanupService(
            RefreshTokenRepository refreshTokenRepository) {
        this.refreshTokenRepository = refreshTokenRepository;
    }

    @Scheduled(cron = "0 0 2 * * *")
    @Transactional
    public void deleteExpiredRefreshTokens() {

        LocalDateTime now = LocalDateTime.now();

        int deletedCount = 0;
        int batchLimit = 500;

        while (deletedCount < batchLimit) {

            List<RefreshToken> expiredTokens =
                    refreshTokenRepository.findExpiredTokensWithoutPredecessor(
                            now, PageRequest.of(0, 1));

            if (expiredTokens.isEmpty()) {
                break;
            }

            refreshTokenRepository.delete(expiredTokens.get(0));
            refreshTokenRepository.flush();

            deletedCount++;
        }
    }
}
