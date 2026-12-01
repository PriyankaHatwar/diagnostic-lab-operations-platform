
package com.diagnosticlab.iam.repository;

import java.time.LocalDateTime;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.diagnosticlab.iam.domain.LoginAttempt;

@Repository
public interface LoginAttemptRepository
        extends JpaRepository<LoginAttempt, Long> {

    @Query("""
            SELECT COUNT(la)
            FROM LoginAttempt la
            WHERE la.identifier = :identifier
            AND la.success = false
            AND la.attemptedAt >= :since
            """)
    long countRecentFailedAttempts(
            @Param("identifier") String identifier,
            @Param("since") LocalDateTime since);
}
