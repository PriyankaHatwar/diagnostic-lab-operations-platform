
package com.diagnosticlab.notification.dto;

import java.time.LocalDateTime;

import com.diagnosticlab.notification.domain.Notification;

public class NotificationResponse {

    private Long id;
    private Long reportId;
    private String notificationType;
    private String subject;
    private String message;
    private String status;
    private LocalDateTime createdAt;
    private LocalDateTime readAt;

    public NotificationResponse(Notification notification) {
        this.id = notification.getId();
        this.reportId = notification.getReportId();
        this.notificationType = notification.getNotificationType();
        this.subject = notification.getSubject();
        this.message = notification.getMessage();
        this.status = notification.getStatus();
        this.createdAt = notification.getCreatedAt();
        this.readAt = notification.getReadAt();
    }

    public Long getId() {
        return id;
    }

    public Long getReportId() {
        return reportId;
    }

    public String getNotificationType() {
        return notificationType;
    }

    public String getSubject() {
        return subject;
    }

    public String getMessage() {
        return message;
    }

    public String getStatus() {
        return status;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getReadAt() {
        return readAt;
    }
}
