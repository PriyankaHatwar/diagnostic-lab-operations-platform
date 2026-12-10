package com.diagnosticlab.notification.listener;

import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import com.diagnosticlab.notification.event.ReportReleasedEvent;
import com.diagnosticlab.notification.service.NotificationCreationService;

@Component
public class ReportReleasedEventListener {

    private final NotificationCreationService notificationCreationService;

    public ReportReleasedEventListener(
            NotificationCreationService notificationCreationService) {
        this.notificationCreationService = notificationCreationService;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void handleReportReleased(ReportReleasedEvent event) {

        notificationCreationService.createReportReleasedNotifications(event);
    }
}