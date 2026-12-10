
package com.diagnosticlab.notification.service;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.diagnosticlab.common.exception.OrganizationAccessDeniedException;
import com.diagnosticlab.iam.service.OrganizationService;
import com.diagnosticlab.notification.domain.Notification;
import com.diagnosticlab.notification.dto.NotificationResponse;
import com.diagnosticlab.notification.repository.NotificationRepository;

@Service
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final OrganizationService organizationService;

    public NotificationService(
            NotificationRepository notificationRepository,
            OrganizationService organizationService) {
        this.notificationRepository = notificationRepository;
        this.organizationService = organizationService;
    }

    @Transactional(readOnly = true)
    public List<NotificationResponse> getNotifications(Long organizationId) {

        organizationService.verifyOrganizationAdmin(organizationId);

        Long membershipId = getActiveAdminMembershipId(organizationId);

        return notificationRepository
                .findAllByOrganizationIdAndRecipientMembershipIdAndChannelOrderByCreatedAtDesc(
                        organizationId,
                        membershipId,
                        "IN_APP")
                .stream()
                .map(NotificationResponse::new)
                .toList();
    }

    @Transactional
    public NotificationResponse markAsRead(
            Long organizationId,
            Long notificationId) {

        organizationService.verifyOrganizationAdmin(organizationId);

        Long membershipId = getActiveAdminMembershipId(organizationId);

        Notification notification = notificationRepository
                .findByIdAndOrganizationId(notificationId, organizationId)
                .orElseThrow(() ->
                        new OrganizationAccessDeniedException(
                                "Notification not found."));

        if (!"IN_APP".equals(notification.getChannel())
                || !membershipId.equals(notification.getRecipientMembershipId())) {
            throw new OrganizationAccessDeniedException(
                    "You cannot access this notification.");
        }

        if (notification.getReadAt() == null) {
            notification.setReadAt(LocalDateTime.now());
            notificationRepository.save(notification);
        }

        return new NotificationResponse(notification);
    }

    private Long getActiveAdminMembershipId(Long organizationId) {

        return notificationRepository
                .findAllByOrganizationIdAndRecipientMembershipIdAndChannelOrderByCreatedAtDesc(
                        organizationId,
                        getCurrentMembershipId(organizationId),
                        "IN_APP")
                .stream()
                .findFirst()
                .map(Notification::getRecipientMembershipId)
                .orElseGet(() -> getCurrentMembershipId(organizationId));
    }

    private Long getCurrentMembershipId(Long organizationId) {
        return organizationService.getActiveMembershipId(organizationId);
    }
}
