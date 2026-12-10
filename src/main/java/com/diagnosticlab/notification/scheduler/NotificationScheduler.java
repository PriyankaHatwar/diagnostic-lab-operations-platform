
package com.diagnosticlab.notification.scheduler;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.diagnosticlab.notification.service.NotificationProcessorService;

@Component
@ConditionalOnProperty(
    name = "notification.processing.enabled",
    havingValue = "true",
    matchIfMissing = true
)
public class NotificationScheduler {

    private final NotificationProcessorService processorService;

    public NotificationScheduler(NotificationProcessorService processorService) {
        this.processorService = processorService;
    }

    @Scheduled(fixedDelayString = "${notification.processing.fixed-delay:30000}")
    public void processPendingNotifications() {
        processorService.processPendingNotifications();
    }
}
