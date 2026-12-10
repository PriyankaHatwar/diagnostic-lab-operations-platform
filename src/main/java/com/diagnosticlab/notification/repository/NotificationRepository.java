
package com.diagnosticlab.notification.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.diagnosticlab.notification.domain.Notification;

public interface NotificationRepository
        extends JpaRepository<Notification, Long> {

    Optional<Notification> findByIdAndOrganizationId(
            Long notificationId,
            Long organizationId
    );

    Optional<Notification> findByOrganizationIdAndIdempotencyKey(
            Long organizationId,
            String idempotencyKey
    );

    boolean existsByOrganizationIdAndIdempotencyKey(
            Long organizationId,
            String idempotencyKey
    );

    List<Notification>
            findAllByOrganizationIdAndRecipientMembershipIdAndChannelAndReadAtIsNullOrderByCreatedAtDesc(
                    Long organizationId,
                    Long recipientMembershipId,
                    String channel
            );

    List<Notification>
            findAllByOrganizationIdAndRecipientMembershipIdAndChannelOrderByCreatedAtDesc(
                    Long organizationId,
                    Long recipientMembershipId,
                    String channel
            );

    @Query("""
            SELECT n
            FROM Notification n
            WHERE n.channel = 'EMAIL'
              AND n.status = 'PENDING'
              AND (
                  n.scheduledAt IS NULL
                  OR n.scheduledAt <= :currentTime
              )
            ORDER BY n.createdAt ASC
            """)
    List<Notification> findPendingEmailNotifications(
            @Param("currentTime") LocalDateTime currentTime,
            Pageable pageable
    );
}
