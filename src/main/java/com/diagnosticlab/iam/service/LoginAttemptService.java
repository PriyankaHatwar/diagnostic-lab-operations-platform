
package com.diagnosticlab.iam.service;

import java.time.LocalDateTime;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.diagnosticlab.iam.domain.LoginAttempt;
import com.diagnosticlab.iam.repository.LoginAttemptRepository;

@Service
public class LoginAttemptService {

    private static final int MAX_FAILED_ATTEMPTS = 5;
    private static final int LOCKOUT_WINDOW_MINUTES = 15;

    private final LoginAttemptRepository loginAttemptRepository;

    public LoginAttemptService(
            LoginAttemptRepository loginAttemptRepository) {
        this.loginAttemptRepository = loginAttemptRepository;
    }

    @Transactional(readOnly = true)
    public boolean isLocked(String identifier) {

        LocalDateTime since = LocalDateTime.now()
                .minusMinutes(LOCKOUT_WINDOW_MINUTES);

        long failedAttempts =
                loginAttemptRepository.countRecentFailedAttempts(
                        identifier, since);

        return failedAttempts >= MAX_FAILED_ATTEMPTS;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void recordAttempt(
            Long userId,
            String identifier,
            String ipAddress,
            boolean success) {

        LoginAttempt attempt = new LoginAttempt();

        attempt.setUserId(userId);
        attempt.setIdentifier(identifier);
        attempt.setIpAddress(ipAddress);
        attempt.setSuccess(success);

        loginAttemptRepository.save(attempt);
    }
}
