
package com.diagnosticlab.report.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;

import com.diagnosticlab.iam.service.OrganizationService;import com.diagnosticlab.order.domain.OrderTest;
import com.diagnosticlab.order.domain.TestOrder;
import com.diagnosticlab.order.repository.OrderTestRepository;
import com.diagnosticlab.order.repository.TestOrderRepository;
import com.diagnosticlab.report.domain.Report;
import com.diagnosticlab.report.dto.ReportResponse;
import com.diagnosticlab.report.repository.ReportRepository;
import com.diagnosticlab.report.repository.ReportResultSnapshotRepository;
import com.diagnosticlab.result.domain.TestResult;
import com.diagnosticlab.result.repository.ResultDetailRepository;
import com.diagnosticlab.result.repository.TestResultRepository;

@ExtendWith(MockitoExtension.class)
class ReportServiceTest {

    @Mock
    private ReportRepository reportRepository;

    @Mock
    private ReportResultSnapshotRepository reportResultSnapshotRepository;

    @Mock
    private TestOrderRepository testOrderRepository;

    @Mock
    private OrderTestRepository orderTestRepository;

    @Mock
    private TestResultRepository testResultRepository;

    @Mock
    private ResultDetailRepository resultDetailRepository;

    @Mock
    private OrganizationService organizationService;

    @InjectMocks
    private ReportService reportService;

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    private void authenticateUser() {
        Jwt jwt = Jwt.withTokenValue("test-token")
                .header("alg", "none")
                .subject("7")
                .build();

        var authentication =
                new UsernamePasswordAuthenticationToken(jwt, null);

        SecurityContextHolder.getContext()
                .setAuthentication(authentication);
    }

    @Test
    void shouldRejectReportWhenOrderHasNoTests() {
        Long organizationId = 9L;
        Long orderId = 3L;

        when(testOrderRepository.findByIdAndOrganizationId(orderId, organizationId))
                .thenReturn(Optional.of(new TestOrder()));

        when(orderTestRepository.findAllByOrderIdAndOrganizationId(
                orderId, organizationId))
                .thenReturn(List.of());

        assertThrows(IllegalStateException.class,
                () -> reportService.generateReport(organizationId, orderId));

        verify(reportRepository, never()).save(any());
    }

    @Test
    void shouldRejectReportWhenResultIsMissing() {
        Long organizationId = 9L;
        Long orderId = 3L;
        Long orderTestId = 4L;

        OrderTest orderTest = mock(OrderTest.class);
        when(orderTest.getId()).thenReturn(4L);

        when(testOrderRepository.findByIdAndOrganizationId(orderId, organizationId))
                .thenReturn(Optional.of(new TestOrder()));

        when(orderTestRepository.findAllByOrderIdAndOrganizationId(
                orderId, organizationId))
                .thenReturn(List.of(orderTest));

        when(testResultRepository.findByOrganizationIdAndOrderTestId(
                organizationId, orderTestId))
                .thenReturn(Optional.empty());

        assertThrows(IllegalStateException.class,
                () -> reportService.generateReport(organizationId, orderId));

        verify(reportRepository, never()).save(any());
    }

    @Test
    void shouldRejectReportWhenResultIsNotVerified() {
        Long organizationId = 9L;
        Long orderId = 3L;
        Long orderTestId = 4L;

        OrderTest orderTest = mock(OrderTest.class);
        when(orderTest.getId()).thenReturn(orderTestId);

        TestResult testResult = new TestResult();
        testResult.setResultStatus("ENTERED");

        when(testOrderRepository.findByIdAndOrganizationId(orderId, organizationId))
                .thenReturn(Optional.of(new TestOrder()));

        when(orderTestRepository.findAllByOrderIdAndOrganizationId(
                orderId, organizationId))
                .thenReturn(List.of(orderTest));

        when(testResultRepository.findByOrganizationIdAndOrderTestId(
                organizationId, orderTestId))
                .thenReturn(Optional.of(testResult));

        assertThrows(IllegalStateException.class,
                () -> reportService.generateReport(organizationId, orderId));

        verify(reportRepository, never()).save(any());
    }

    @Test
    void shouldRejectReportForUnknownOrder() {
        Long organizationId = 9L;
        Long orderId = 999L;

        when(testOrderRepository.findByIdAndOrganizationId(orderId, organizationId))
                .thenReturn(Optional.empty());

        assertThrows(IllegalStateException.class,
                () -> reportService.generateReport(organizationId, orderId));

        verify(reportRepository, never()).save(any());
    }

    @Test
    void shouldRejectReleaseWhenReportIsNotDraft() {
        Long organizationId = 9L;
        Long reportId = 1L;

        Report report = new Report();
        report.setOrganizationId(organizationId);
        report.setOrderId(3L);
        report.setStatus("RELEASED");

        when(reportRepository.findByIdAndOrganizationId(reportId, organizationId))
                .thenReturn(Optional.of(report));

        assertThrows(IllegalStateException.class,
                () -> reportService.releaseReport(organizationId, reportId));

        verify(reportRepository, never()).save(any());
    }
}
