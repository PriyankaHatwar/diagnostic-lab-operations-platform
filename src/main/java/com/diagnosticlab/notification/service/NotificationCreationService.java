package com.diagnosticlab.notification.service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.diagnosticlab.iam.domain.OrganizationMembership;
import com.diagnosticlab.iam.repository.OrganizationMembershipRepository;
import com.diagnosticlab.notification.domain.Notification;
import com.diagnosticlab.notification.event.ReportReleasedEvent;
import com.diagnosticlab.notification.repository.NotificationRepository;
import com.diagnosticlab.order.domain.TestOrder;
import com.diagnosticlab.order.repository.TestOrderRepository;
import com.diagnosticlab.patient.domain.Patient;
import com.diagnosticlab.patient.repository.PatientRepository;

@Service
public class NotificationCreationService {

    private final NotificationRepository notificationRepository;
    private final PatientRepository patientRepository;
    private final TestOrderRepository testOrderRepository;
    private final OrganizationMembershipRepository membershipRepository;

    public NotificationCreationService(
            NotificationRepository notificationRepository,
            PatientRepository patientRepository,
            TestOrderRepository testOrderRepository,
            OrganizationMembershipRepository membershipRepository) {

        this.notificationRepository = notificationRepository;
        this.patientRepository = patientRepository;
        this.testOrderRepository = testOrderRepository;
        this.membershipRepository = membershipRepository;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void createReportReleasedNotifications(
            ReportReleasedEvent event) {

        Long organizationId = event.organizationId();
        Long reportId = event.reportId();

        Optional<TestOrder> orderOptional =
                testOrderRepository.findByIdAndOrganizationId(
                        event.orderId(),
                        organizationId
                );

        if (orderOptional.isPresent()) {

            TestOrder order = orderOptional.get();

            Optional<Patient> patientOptional =
                    patientRepository.findByIdAndOrganizationId(
                            order.getPatientId(),
                            organizationId
                    );

            if (patientOptional.isPresent()) {

                Patient patient = patientOptional.get();

                if ("ACTIVE".equals(patient.getStatus())
                        && patient.getEmail() != null
                        && !patient.getEmail().isBlank()) {

                    createEmailNotification(
                            organizationId,
                            reportId,
                            patient.getEmail()
                    );
                }
            }
        }

        List<Long> membershipIds =
                membershipRepository.findActiveMembershipIdsByOrganizationAndRole(
                        organizationId,
                        "ORGANIZATION_ADMIN"
                );

        for (Long membershipId : membershipIds) {
            createInAppNotification(
                    organizationId,
                    reportId,
                    membershipId
            );
        }
    }

    private void createEmailNotification(
            Long organizationId,
            Long reportId,
            String email) {

        String idempotencyKey =
                "REPORT_RELEASED:EMAIL:" + reportId;

        if (notificationRepository
                .existsByOrganizationIdAndIdempotencyKey(
                        organizationId,
                        idempotencyKey
                )) {
            return;
        }

        Notification notification = new Notification();

        notification.setOrganizationId(organizationId);
        notification.setReportId(reportId);
        notification.setRecipient(email);
        notification.setChannel("EMAIL");
        notification.setNotificationType("REPORT_RELEASED");
        notification.setSubject("Your diagnostic report is available");
        notification.setMessage(
                "Your diagnostic report is available. "
                        + "Please contact the laboratory for assistance."
        );
        notification.setStatus("PENDING");
        notification.setIdempotencyKey(idempotencyKey);

        notificationRepository.save(notification);
    }

    private void createInAppNotification(
            Long organizationId,
            Long reportId,
            Long membershipId) {

        String idempotencyKey =
                "REPORT_RELEASED:IN_APP:"
                        + reportId + ":" + membershipId;

        if (notificationRepository
                .existsByOrganizationIdAndIdempotencyKey(
                        organizationId,
                        idempotencyKey
                )) {
            return;
        }

        Notification notification = new Notification();

        notification.setOrganizationId(organizationId);
        notification.setReportId(reportId);
        notification.setRecipientMembershipId(membershipId);
        notification.setChannel("IN_APP");
        notification.setNotificationType("REPORT_RELEASED");
        notification.setSubject("Report released");
        notification.setMessage(
                "A report has been released. Report ID: " + reportId
        );
        notification.setStatus("SENT");
        notification.setIdempotencyKey(idempotencyKey);
        notification.setSentAt(LocalDateTime.now());

        notificationRepository.save(notification);
    }
}