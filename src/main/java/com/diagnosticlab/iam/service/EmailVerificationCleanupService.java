
package com.diagnosticlab.iam.service;

import java.time.LocalDateTime;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.diagnosticlab.iam.repository.EmailVerificationTokenRepository;

@Service
public class EmailVerificationCleanupService {

    private static final Logger log =
            LoggerFactory.getLogger(EmailVerificationCleanupService.class);

    private static final int BATCH_SIZE = 500;

    private final EmailVerificationTokenRepository tokenRepository;

    public EmailVerificationCleanupService(
            EmailVerificationTokenRepository tokenRepository) {
        this.tokenRepository = tokenRepository;
    }

    @Scheduled(cron = "0 30 2 * * *")
    @Transactional
    public void cleanupExpiredAndConsumedTokens() {

        int totalDeleted = 0;
        int deleted;

        do {
            deleted = tokenRepository.deleteExpiredOrConsumedTokens(
                    LocalDateTime.now(),
                    BATCH_SIZE);

            totalDeleted += deleted;

        } while (deleted == BATCH_SIZE);

        if (totalDeleted > 0) {
            log.info(
                    "Email verification cleanup completed. Deleted {} records.",
                    totalDeleted);
        }
    }
}
