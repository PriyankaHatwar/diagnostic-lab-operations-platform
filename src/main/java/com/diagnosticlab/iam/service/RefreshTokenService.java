
package com.diagnosticlab.iam.service;

import com.diagnosticlab.iam.repository.UserRepository;
import com.diagnosticlab.iam.domain.User;
import com.diagnosticlab.common.exception.InvalidRefreshTokenException;
import com.diagnosticlab.iam.dto.RefreshResponse;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.HexFormat;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.diagnosticlab.iam.domain.RefreshToken;
import com.diagnosticlab.iam.repository.RefreshTokenRepository;

@Service
public class RefreshTokenService {

    private final RefreshTokenRepository refreshTokenRepository;
    private final UserRepository userRepository;
    private final JwtService jwtService;

    private final SecureRandom secureRandom = new SecureRandom();
    private final long refreshTokenExpiration;

    public RefreshTokenService(
            RefreshTokenRepository refreshTokenRepository,
            UserRepository userRepository,
            JwtService jwtService,
            @Value("${app.jwt.refresh-token-expiration}") long refreshTokenExpiration) {

        this.refreshTokenRepository = refreshTokenRepository;
        this.userRepository = userRepository;
        this.jwtService = jwtService;
        this.refreshTokenExpiration = refreshTokenExpiration;
    }

    private String generateRawToken() {

        byte[] randomBytes = new byte[32];
        secureRandom.nextBytes(randomBytes);

        return Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(randomBytes);
    }

    private String hashToken(String rawToken) {

        try {
            MessageDigest messageDigest = MessageDigest.getInstance("SHA-256");

            byte[] hashBytes = messageDigest.digest(
                    rawToken.getBytes(StandardCharsets.UTF_8));

            return HexFormat.of().formatHex(hashBytes);

        } catch (Exception exception) {
            throw new IllegalStateException(
                    "Unable to hash refresh token.", exception);
        }
    }

    @Transactional
    public String createRefreshToken(Long userId) {

        // Generate the original refresh token.
        String rawToken = generateRawToken();

        // Store only its SHA-256 hash in the database.
        RefreshToken refreshToken = new RefreshToken();
        refreshToken.setUserId(userId);
        refreshToken.setTokenHash(hashToken(rawToken));

        // Set expiry using the configured duration.
        refreshToken.setExpiresAt(
                LocalDateTime.now().plusNanos(
                        refreshTokenExpiration * 1_000_000));

        refreshTokenRepository.save(refreshToken);

        // Return the original token to the client.
        return rawToken;
    }

    @Transactional
    public RefreshResponse refreshAccessToken(String rawToken) {

        // Find the refresh token using its hash and lock the database row.
        String tokenHash = hashToken(rawToken);

        RefreshToken oldToken = refreshTokenRepository
                .findByTokenHashForUpdate(tokenHash)
                .orElseThrow(() -> new InvalidRefreshTokenException(
                        "Invalid or expired refresh token."));

        LocalDateTime now = LocalDateTime.now();

        // Reject revoked or expired tokens.
        if (oldToken.getRevokedAt() != null
                || !oldToken.getExpiresAt().isAfter(now)) {

            throw new InvalidRefreshTokenException(
                    "Invalid or expired refresh token.");
        }

        // Verify that the user still exists and is active.
        User user = userRepository.findById(oldToken.getUserId())
                .orElseThrow(() -> new InvalidRefreshTokenException(
                        "Invalid or expired refresh token."));

        if (!"ACTIVE".equals(user.getStatus())) {
            throw new InvalidRefreshTokenException(
                    "Invalid or expired refresh token.");
        }

        // Generate and save a replacement refresh token.
        String newRawToken = generateRawToken();

        RefreshToken newToken = new RefreshToken();
        newToken.setUserId(user.getId());
        newToken.setTokenHash(hashToken(newRawToken));
        newToken.setExpiresAt(
                now.plusNanos(refreshTokenExpiration * 1_000_000));

        newToken = refreshTokenRepository.saveAndFlush(newToken);

        // Revoke the old token and link it to the replacement.
        oldToken.setRevokedAt(now);
        oldToken.setReplacedByTokenId(newToken.getId());

        refreshTokenRepository.save(oldToken);

        // Generate a new access token with the current token version.
        String newAccessToken = jwtService.generateAccessToken(
                user.getId(),
                user.getEmail(),
                user.getTokenVersion());

        return new RefreshResponse(
                "Token refreshed successfully.",
                newAccessToken,
                newRawToken,
                "Bearer",
                900);
    }

    @Transactional
    public void revokeRefreshToken(String rawToken) {

        // Find the token using its hash.
        String tokenHash = hashToken(rawToken);

        refreshTokenRepository.findByTokenHash(tokenHash)
                .ifPresent(refreshToken -> {

                    // Revoke only if it has not already been revoked.
                    if (refreshToken.getRevokedAt() == null) {
                        refreshToken.setRevokedAt(LocalDateTime.now());
                        refreshTokenRepository.save(refreshToken);
                    }
                });
    }
}
