
package com.diagnosticlab.notification.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.diagnosticlab.common.exception.OrganizationAccessDeniedException;
import com.diagnosticlab.iam.service.OrganizationService;
import com.diagnosticlab.notification.domain.Notification;
import com.diagnosticlab.notification.repository.NotificationRepository;

@ExtendWith(MockitoExtension.class)
class NotificationServiceTest {

    @Mock
    private NotificationRepository notificationRepository;

    @Mock
    private OrganizationService organizationService;

    @InjectMocks
    private NotificationService notificationService;

    private Notification createNotification() {
        Notification notification = new Notification();
        notification.setOrganizationId(9L);
        notification.setReportId(3L);
        notification.setRecipientMembershipId(9L);
        notification.setChannel("IN_APP");
        notification.setNotificationType("REPORT_RELEASED");
        notification.setSubject("Report released");
        notification.setMessage("A report has been released.");
        notification.setStatus("SENT");
        return notification;
    }

    @Test
    void shouldReturnInAppNotifications() {
        Notification notification = createNotification();

        when(organizationService.getActiveMembershipId(9L))
                .thenReturn(9L);

        when(notificationRepository
                .findAllByOrganizationIdAndRecipientMembershipIdAndChannelOrderByCreatedAtDesc(
                        9L, 9L, "IN_APP"))
                .thenReturn(List.of(notification));

        var response = notificationService.getNotifications(9L);

        assertEquals(1, response.size());
        assertEquals(3L, response.get(0).getReportId());
        verify(organizationService).verifyOrganizationAdmin(9L);
    }

    @Test
    void shouldMarkNotificationAsRead() {
        Notification notification = createNotification();

        when(organizationService.getActiveMembershipId(9L))
                .thenReturn(9L);

        when(notificationRepository.findByIdAndOrganizationId(2L, 9L))
                .thenReturn(Optional.of(notification));

        when(notificationRepository.save(any(Notification.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        var response = notificationService.markAsRead(9L, 2L);

        assertNotNull(response.getReadAt());
        verify(notificationRepository).save(notification);
    }

    @Test
    void shouldRejectAnotherMembershipNotification() {
        Notification notification = createNotification();
        notification.setRecipientMembershipId(10L);

        when(organizationService.getActiveMembershipId(9L))
                .thenReturn(9L);

        when(notificationRepository.findByIdAndOrganizationId(2L, 9L))
                .thenReturn(Optional.of(notification));

        assertThrows(
                OrganizationAccessDeniedException.class,
                () -> notificationService.markAsRead(9L, 2L)
        );

        verify(notificationRepository, never()).save(any());
    }

    @Test
    void shouldRejectNotificationFromAnotherOrganization() {
        when(organizationService.getActiveMembershipId(9L))
                .thenReturn(9L);

        when(notificationRepository.findByIdAndOrganizationId(2L, 9L))
                .thenReturn(Optional.empty());

        assertThrows(
                OrganizationAccessDeniedException.class,
                () -> notificationService.markAsRead(9L, 2L)
        );
    }
}
