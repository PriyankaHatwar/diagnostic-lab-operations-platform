
package com.diagnosticlab.iam.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.diagnosticlab.iam.domain.User;

import jakarta.persistence.LockModeType;

public interface UserRepository extends JpaRepository<User, Long> {

    boolean existsByEmail(String email);

    Optional<User> findByEmail(String email);

    boolean existsByIdAndStatus(Long id, String status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT u FROM User u
            WHERE u.email = :email
            """)
    Optional<User> findByEmailForUpdate(
            @Param("email") String email);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT u FROM User u
            WHERE u.id = :userId
            """)
    Optional<User> findByIdForUpdate(
            @Param("userId") Long userId);

    List<User> findByEmailVerifiedFalseAndCreatedAtBefore(
            LocalDateTime cutoff,
            Pageable pageable);

    List<User> findByEmailVerifiedFalseAndStatusAndCreatedAtBefore(
            String status,
            LocalDateTime cutoff,
            Pageable pageable);
}
