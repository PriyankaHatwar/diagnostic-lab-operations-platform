
package com.diagnosticlab.iam.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.diagnosticlab.iam.domain.PasswordResetToken;

import jakarta.persistence.LockModeType;

public interface PasswordResetTokenRepository
        extends JpaRepository<PasswordResetToken, Long> {

    Optional<PasswordResetToken> findByTokenHash(String tokenHash);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT token
            FROM PasswordResetToken token
            WHERE token.tokenHash = :tokenHash
            """)
    Optional<PasswordResetToken> findByTokenHashForUpdate(
            @Param("tokenHash") String tokenHash);

    List<PasswordResetToken> findByUserIdAndConsumedAtIsNullAndRevokedAtIsNull(
            Long userId);

    Optional<PasswordResetToken> findTopByUserIdOrderByCreatedAtDesc(
            Long userId);

    long countByUserIdAndCreatedAtAfter(
            Long userId,
            LocalDateTime since);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            UPDATE PasswordResetToken token
            SET token.revokedAt = :currentTime
            WHERE token.userId = :userId
              AND token.consumedAt IS NULL
              AND token.revokedAt IS NULL
            """)
    int revokeAllActiveTokens(
            @Param("userId") Long userId,
            @Param("currentTime") LocalDateTime currentTime);
}
