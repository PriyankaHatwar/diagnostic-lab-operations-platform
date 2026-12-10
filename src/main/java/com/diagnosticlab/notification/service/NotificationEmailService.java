
package com.diagnosticlab.notification.service;

import org.springframework.stereotype.Service;

import com.diagnosticlab.iam.service.EmailService;

@Service
public class NotificationEmailService {

    private final EmailService emailService;

    public NotificationEmailService(EmailService emailService) {
        this.emailService = emailService;
    }

    public void sendNotification(
            String recipientEmail,
            String subject,
            String message) {

        emailService.sendNotificationEmail(
                recipientEmail,
                subject,
                message
        );
    }
}
