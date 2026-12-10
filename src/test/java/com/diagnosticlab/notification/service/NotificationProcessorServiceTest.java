
package com.diagnosticlab.notification.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.diagnosticlab.notification.domain.Notification;
import com.diagnosticlab.notification.domain.NotificationAttempt;
import com.diagnosticlab.notification.repository.NotificationAttemptRepository;
import com.diagnosticlab.notification.repository.NotificationRepository;

@ExtendWith(MockitoExtension.class)
class NotificationProcessorServiceTest {

    @Mock
    private NotificationRepository notificationRepository;

    @Mock
    private NotificationAttemptRepository attemptRepository;

    @Mock
    private NotificationEmailService emailService;

    @InjectMocks
    private NotificationProcessorService processorService;

    private Notification createPendingNotification() {

        Notification notification = new Notification();

        notification.setOrganizationId(9L);
        notification.setReportId(3L);
        notification.setRecipient("patient@example.com");
        notification.setChannel("EMAIL");
        notification.setNotificationType("REPORT_RELEASED");
        notification.setSubject("Your diagnostic report is available");
        notification.setMessage("Your diagnostic report is available.");
        notification.setStatus("PENDING");
        notification.setIdempotencyKey("REPORT_RELEASED:EMAIL:3");

        return notification;
    }

    private void mockPendingNotification(Notification notification) {

        when(notificationRepository.findPendingEmailNotifications(
                any(LocalDateTime.class),
                any()
        )).thenReturn(List.of(notification));

        when(notificationRepository.save(any(Notification.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void shouldSendEmailSuccessfully() {

        Notification notification = createPendingNotification();
        mockPendingNotification(notification);

        when(attemptRepository.countByOrganizationIdAndNotificationId(
                9L, null
        )).thenReturn(0);

        processorService.processPendingNotifications();

        assertEquals("SENT", notification.getStatus());
        assertNotNull(notification.getSentAt());

        ArgumentCaptor<NotificationAttempt> captor =
                ArgumentCaptor.forClass(NotificationAttempt.class);

        verify(attemptRepository).save(captor.capture());

        assertEquals("SUCCESS", captor.getValue().getStatus());
        assertEquals(1, captor.getValue().getAttemptNumber());

        verify(emailService).sendNotification(
                "patient@example.com",
                "Your diagnostic report is available",
                "Your diagnostic report is available."
        );
    }

    @Test
    void shouldScheduleRetryAfterFirstFailure() {

        Notification notification = createPendingNotification();
        mockPendingNotification(notification);

        when(attemptRepository.countByOrganizationIdAndNotificationId(
                9L, null
        )).thenReturn(0);

        doThrow(new RuntimeException("Email provider unavailable"))
                .when(emailService)
                .sendNotification(anyString(), anyString(), anyString());

        processorService.processPendingNotifications();

        assertEquals("PENDING", notification.getStatus());
        assertNotNull(notification.getScheduledAt());

        ArgumentCaptor<NotificationAttempt> captor =
                ArgumentCaptor.forClass(NotificationAttempt.class);

        verify(attemptRepository).save(captor.capture());

        assertEquals("FAILED", captor.getValue().getStatus());
        assertEquals(1, captor.getValue().getAttemptNumber());
        assertNotNull(captor.getValue().getNextRetryAt());
    }

    @Test
    void shouldScheduleRetryAfterSecondFailure() {

        Notification notification = createPendingNotification();
        mockPendingNotification(notification);

        when(attemptRepository.countByOrganizationIdAndNotificationId(
                9L, null
        )).thenReturn(1);

        doThrow(new RuntimeException("Email provider unavailable"))
                .when(emailService)
                .sendNotification(anyString(), anyString(), anyString());

        processorService.processPendingNotifications();

        assertEquals("PENDING", notification.getStatus());
        assertNotNull(notification.getScheduledAt());

        ArgumentCaptor<NotificationAttempt> captor =
                ArgumentCaptor.forClass(NotificationAttempt.class);

        verify(attemptRepository).save(captor.capture());

        assertEquals("FAILED", captor.getValue().getStatus());
        assertEquals(2, captor.getValue().getAttemptNumber());
        assertNotNull(captor.getValue().getNextRetryAt());
    }

    @Test
    void shouldMarkNotificationFailedAfterThirdAttempt() {

        Notification notification = createPendingNotification();
        mockPendingNotification(notification);

        when(attemptRepository.countByOrganizationIdAndNotificationId(
                9L, null
        )).thenReturn(2);

        doThrow(new RuntimeException("Email provider unavailable"))
                .when(emailService)
                .sendNotification(anyString(), anyString(), anyString());

        processorService.processPendingNotifications();

        assertEquals("FAILED", notification.getStatus());

        ArgumentCaptor<NotificationAttempt> captor =
                ArgumentCaptor.forClass(NotificationAttempt.class);

        verify(attemptRepository).save(captor.capture());

        assertEquals("FAILED", captor.getValue().getStatus());
        assertEquals(3, captor.getValue().getAttemptNumber());
        assertNull(captor.getValue().getNextRetryAt());
    }
}
