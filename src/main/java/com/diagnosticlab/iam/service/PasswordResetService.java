
package com.diagnosticlab.iam.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.mail.MailException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.diagnosticlab.common.exception.InvalidPasswordResetTokenException;
import com.diagnosticlab.iam.domain.PasswordResetToken;
import com.diagnosticlab.iam.domain.User;
import com.diagnosticlab.iam.dto.PasswordResetResponse;
import com.diagnosticlab.iam.repository.PasswordResetTokenRepository;
import com.diagnosticlab.iam.repository.RefreshTokenRepository;
import com.diagnosticlab.iam.repository.UserRepository;

@Service
public class PasswordResetService {

    private static final Logger logger =
            LoggerFactory.getLogger(PasswordResetService.class);

    private static final int TOKEN_VALIDITY_MINUTES = 15;
    private static final int MAX_REQUESTS_PER_HOUR = 3;
    private static final int REQUEST_COOLDOWN_SECONDS = 60;

    private static final String GENERIC_MESSAGE =
            "If the email address is registered and eligible, "
            + "password reset instructions will be sent.";

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private final UserRepository userRepository;
    private final PasswordResetTokenRepository tokenRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final EmailService emailService;

    public PasswordResetService(
            UserRepository userRepository,
            PasswordResetTokenRepository tokenRepository,
            RefreshTokenRepository refreshTokenRepository,
            PasswordEncoder passwordEncoder,
            EmailService emailService) {

        this.userRepository = userRepository;
        this.tokenRepository = tokenRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.emailService = emailService;
    }

    @Transactional
    public PasswordResetResponse forgotPassword(String email) {

        String normalizedEmail =
                email.trim().toLowerCase(Locale.ROOT);

        User user = userRepository
                .findByEmailForUpdate(normalizedEmail)
                .orElse(null);

        if (user == null
                || !"ACTIVE".equals(user.getStatus())
                || !user.isEmailVerified()) {

            return new PasswordResetResponse(GENERIC_MESSAGE);
        }

        LocalDateTime now = LocalDateTime.now();

        var latestToken = tokenRepository
                .findTopByUserIdOrderByCreatedAtDesc(user.getId());

        if (latestToken.isPresent()) {

            LocalDateTime lastRequestTime =
                    latestToken.get().getCreatedAt();

            if (lastRequestTime != null
                    && lastRequestTime
                            .plusSeconds(REQUEST_COOLDOWN_SECONDS)
                            .isAfter(now)) {

                return new PasswordResetResponse(GENERIC_MESSAGE);
            }
        }

        long requestCount = tokenRepository
                .countByUserIdAndCreatedAtAfter(
                        user.getId(),
                        now.minusHours(1));

        if (requestCount >= MAX_REQUESTS_PER_HOUR) {
            return new PasswordResetResponse(GENERIC_MESSAGE);
        }

        // Revoke previously active password-reset tokens.
        List<PasswordResetToken> activeTokens = tokenRepository
                .findByUserIdAndConsumedAtIsNullAndRevokedAtIsNull(
                        user.getId());

        for (PasswordResetToken oldToken : activeTokens) {
            oldToken.setRevokedAt(now);
        }

        tokenRepository.saveAll(activeTokens);

        // Generate a cryptographically secure random token.
        String rawToken = generateSecureToken();

        PasswordResetToken resetToken = new PasswordResetToken();

        resetToken.setUserId(user.getId());
        resetToken.setTokenHash(hashToken(rawToken));
        resetToken.setExpiresAt(
                now.plusMinutes(TOKEN_VALIDITY_MINUTES));

        tokenRepository.saveAndFlush(resetToken);

        // Send the raw token only through email.
        try {
            emailService.sendPasswordResetToken(
                    user.getEmail(),
                    rawToken);

        } catch (MailException exception) {

            // Do not leave an unusable token active.
            resetToken.setRevokedAt(LocalDateTime.now());
            tokenRepository.save(resetToken);

            logger.warn(
                    "Password reset email delivery failed.");
        }

        return new PasswordResetResponse(GENERIC_MESSAGE);
    }

    @Transactional
    public PasswordResetResponse resetPassword(
            String rawToken,
            String newPassword) {

        String submittedHash = hashToken(rawToken);

        PasswordResetToken candidate = tokenRepository
                .findByTokenHash(submittedHash)
                .orElseThrow(() -> invalidResetToken());

        // Lock the user first to maintain a consistent locking order.
        User user = userRepository
                .findByIdForUpdate(candidate.getUserId())
                .orElseThrow(() -> invalidResetToken());

        // Lock and recheck the token before consuming it.
        PasswordResetToken resetToken = tokenRepository
                .findByTokenHashForUpdate(submittedHash)
                .orElseThrow(() -> invalidResetToken());

        LocalDateTime now = LocalDateTime.now();

        if (!resetToken.getUserId().equals(user.getId())
                || resetToken.getConsumedAt() != null
                || resetToken.getRevokedAt() != null
                || !resetToken.getExpiresAt().isAfter(now)
                || !"ACTIVE".equals(user.getStatus())
                || !user.isEmailVerified()) {

            throw invalidResetToken();
        }

        // Update the password using BCrypt.
        user.setPasswordHash(passwordEncoder.encode(newPassword));

        // Invalidate all previously issued access tokens.
        user.setTokenVersion(user.getTokenVersion() + 1);

        userRepository.save(user);

        // Consume the reset token.
        resetToken.setConsumedAt(now);
        tokenRepository.save(resetToken);

        // Revoke all remaining active reset tokens.
        List<PasswordResetToken> otherActiveTokens = tokenRepository
                .findByUserIdAndConsumedAtIsNullAndRevokedAtIsNull(
                        user.getId());

        for (PasswordResetToken otherToken : otherActiveTokens) {
            otherToken.setRevokedAt(now);
        }

        tokenRepository.saveAll(otherActiveTokens);

        // Revoke all active refresh tokens.
        refreshTokenRepository.revokeAllActiveByUserId(
                user.getId(),
                now);

        return new PasswordResetResponse(
                "Password reset successfully. Please log in again.");
    }

    private String generateSecureToken() {

        byte[] randomBytes = new byte[32];

        SECURE_RANDOM.nextBytes(randomBytes);

        return Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(randomBytes);
    }

    private String hashToken(String rawToken) {

        try {
            MessageDigest digest =
                    MessageDigest.getInstance("SHA-256");

            byte[] hash = digest.digest(
                    rawToken.getBytes(StandardCharsets.UTF_8));

            return HexFormat.of().formatHex(hash);

        } catch (NoSuchAlgorithmException exception) {

            throw new IllegalStateException(
                    "Unable to hash password reset token.",
                    exception);
        }
    }

    private InvalidPasswordResetTokenException invalidResetToken() {

        return new InvalidPasswordResetTokenException(
                "Password reset token is invalid or expired.");
    }
}
