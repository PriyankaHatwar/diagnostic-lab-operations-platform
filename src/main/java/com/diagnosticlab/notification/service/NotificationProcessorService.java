
package com.diagnosticlab.notification.service;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.diagnosticlab.notification.domain.Notification;
import com.diagnosticlab.notification.domain.NotificationAttempt;
import com.diagnosticlab.notification.repository.NotificationAttemptRepository;
import com.diagnosticlab.notification.repository.NotificationRepository;

@Service
public class NotificationProcessorService {

    private static final int MAX_ATTEMPTS = 3;
    private static final int BATCH_SIZE = 20;

    private final NotificationRepository notificationRepository;
    private final NotificationAttemptRepository attemptRepository;
    private final NotificationEmailService emailService;

    public NotificationProcessorService(
            NotificationRepository notificationRepository,
            NotificationAttemptRepository attemptRepository,
            NotificationEmailService emailService) {

        this.notificationRepository = notificationRepository;
        this.attemptRepository = attemptRepository;
        this.emailService = emailService;
    }

    @Transactional
    public void processPendingNotifications() {

        LocalDateTime currentTime = LocalDateTime.now();

        List<Notification> notifications =
                notificationRepository.findPendingEmailNotifications(
                        currentTime,
                        PageRequest.of(0, BATCH_SIZE)
                );

        for (Notification notification : notifications) {
            processNotification(notification);
        }
    }

    private void processNotification(Notification notification) {

        notification.setStatus("PROCESSING");
        notificationRepository.save(notification);

        int attemptNumber =
                attemptRepository.countByOrganizationIdAndNotificationId(
                        notification.getOrganizationId(),
                        notification.getId()
                ) + 1;

        LocalDateTime attemptedAt = LocalDateTime.now();

        NotificationAttempt attempt = new NotificationAttempt();
        attempt.setOrganizationId(notification.getOrganizationId());
        attempt.setNotificationId(notification.getId());
        attempt.setAttemptNumber(attemptNumber);
        attempt.setAttemptedAt(attemptedAt);

        try {

            emailService.sendNotification(
                    notification.getRecipient(),
                    notification.getSubject(),
                    notification.getMessage()
            );

            attempt.setStatus("SUCCESS");
            attempt.setProviderResponse("Email sent successfully.");
            attempt.setNextRetryAt(null);

            notification.setStatus("SENT");
            notification.setSentAt(LocalDateTime.now());
            notification.setScheduledAt(null);

        } catch (Exception exception) {

            attempt.setStatus("FAILED");
            attempt.setProviderResponse(
                    exception.getMessage() == null
                            ? "Email sending failed."
                            : exception.getMessage()
            );

            if (attemptNumber < MAX_ATTEMPTS) {

                LocalDateTime nextRetryAt =
                        LocalDateTime.now().plusMinutes(
                                attemptNumber == 1 ? 1 : 5
                        );

                attempt.setNextRetryAt(nextRetryAt);

                notification.setStatus("PENDING");
                notification.setScheduledAt(nextRetryAt);

            } else {

                attempt.setNextRetryAt(null);
                notification.setStatus("FAILED");
            }
        }

        attemptRepository.save(attempt);
        notificationRepository.save(notification);
    }
}
