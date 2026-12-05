
package com.diagnosticlab.iam.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import jakarta.persistence.LockModeType;

import com.diagnosticlab.iam.domain.RefreshToken;

@Repository
public interface RefreshTokenRepository
        extends JpaRepository<RefreshToken, Long> {

    Optional<RefreshToken> findByTokenHash(String tokenHash);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT rt FROM RefreshToken rt WHERE rt.tokenHash = :tokenHash")
    Optional<RefreshToken> findByTokenHashForUpdate(
            @Param("tokenHash") String tokenHash);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Transactional
    @Query("""
            UPDATE RefreshToken rt
            SET rt.revokedAt = :revokedAt
            WHERE rt.userId = :userId
            AND rt.revokedAt IS NULL
            AND rt.expiresAt > :revokedAt
            """)
    int revokeAllActiveByUserId(
            @Param("userId") Long userId,
            @Param("revokedAt") LocalDateTime revokedAt);

    @Query("""
            SELECT rt FROM RefreshToken rt
            WHERE rt.expiresAt < :now
            AND NOT EXISTS (
                SELECT previous.id
                FROM RefreshToken previous
                WHERE previous.replacedByTokenId = rt.id
            )
            ORDER BY rt.createdAt ASC
            """)
    List<RefreshToken> findExpiredTokensWithoutPredecessor(
            @Param("now") LocalDateTime now,
            Pageable pageable);
}
