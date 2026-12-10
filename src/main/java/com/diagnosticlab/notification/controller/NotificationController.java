
package com.diagnosticlab.notification.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.diagnosticlab.notification.dto.NotificationResponse;
import com.diagnosticlab.notification.service.NotificationService;

@RestController
@RequestMapping("/api/v1/organizations/{organizationId}/notifications")
public class NotificationController {

    private final NotificationService notificationService;

    public NotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @GetMapping
    public ResponseEntity<List<NotificationResponse>> getNotifications(
            @PathVariable Long organizationId) {

        return ResponseEntity.ok(
                notificationService.getNotifications(organizationId));
    }

    @PatchMapping("/{notificationId}/read")
    public ResponseEntity<NotificationResponse> markAsRead(
            @PathVariable Long organizationId,
            @PathVariable Long notificationId) {

        return ResponseEntity.ok(
                notificationService.markAsRead(
                        organizationId,
                        notificationId));
    }
}
