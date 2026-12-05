
package com.diagnosticlab.iam.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import jakarta.persistence.LockModeType;

import com.diagnosticlab.iam.domain.EmailVerificationToken;

public interface EmailVerificationTokenRepository
        extends JpaRepository<EmailVerificationToken, Long> {

    List<EmailVerificationToken> findByUserIdOrderByCreatedAtDesc(
            Long userId);

    Optional<EmailVerificationToken> findTopByUserIdOrderByCreatedAtDesc(
            Long userId);

    long countByUserIdAndCreatedAtAfter(
            Long userId, LocalDateTime time);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT token
        FROM EmailVerificationToken token
        WHERE token.userId = :userId
        AND token.consumedAt IS NULL
        ORDER BY token.createdAt DESC
        """)
    List<EmailVerificationToken> findActiveTokensForUpdate(
            @Param("userId") Long userId);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query(value = """
        UPDATE email_verification_tokens
        SET consumed_at = :currentTime
        WHERE user_id = :userId
          AND consumed_at IS NULL
        """, nativeQuery = true)
    int invalidateAllActiveTokens(
            @Param("userId") Long userId,
            @Param("currentTime") LocalDateTime currentTime);

    @Modifying
    @Query(value = """
        DELETE FROM email_verification_tokens
        WHERE consumed_at IS NOT NULL
           OR expires_at < :currentTime
        LIMIT :batchSize
        """, nativeQuery = true)
    int deleteExpiredOrConsumedTokens(
            @Param("currentTime") LocalDateTime currentTime,
            @Param("batchSize") int batchSize);
}
