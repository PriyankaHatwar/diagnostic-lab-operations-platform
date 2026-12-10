package com.diagnosticlab.notification.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.diagnosticlab.notification.domain.NotificationAttempt;

public interface NotificationAttemptRepository
        extends JpaRepository<NotificationAttempt, Long> {

    List<NotificationAttempt>
            findAllByOrganizationIdAndNotificationIdOrderByAttemptNumberAsc(
                    Long organizationId,
                    Long notificationId
            );

    int countByOrganizationIdAndNotificationId(
            Long organizationId,
            Long notificationId
    );
}