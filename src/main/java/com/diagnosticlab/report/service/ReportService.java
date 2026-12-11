
package com.diagnosticlab.report.service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.diagnosticlab.audit.service.AuditService;
import com.diagnosticlab.iam.service.OrganizationService;
import com.diagnosticlab.order.domain.OrderTest;
import com.diagnosticlab.order.repository.OrderTestRepository;
import com.diagnosticlab.order.repository.TestOrderRepository;
import com.diagnosticlab.report.domain.Report;
import com.diagnosticlab.report.domain.ReportResultSnapshot;
import com.diagnosticlab.report.dto.ReportResponse;
import com.diagnosticlab.report.dto.ReportResultSnapshotResponse;
import com.diagnosticlab.report.repository.ReportRepository;
import com.diagnosticlab.report.repository.ReportResultSnapshotRepository;
import com.diagnosticlab.result.domain.ResultDetail;
import com.diagnosticlab.result.domain.TestResult;
import com.diagnosticlab.result.repository.ResultDetailRepository;
import com.diagnosticlab.result.repository.TestResultRepository;
import org.springframework.context.ApplicationEventPublisher;
import com.diagnosticlab.notification.event.ReportReleasedEvent;

@Service
public class ReportService {

    private final ReportRepository reportRepository;
    private final ReportResultSnapshotRepository snapshotRepository;
    private final TestOrderRepository testOrderRepository;
    private final OrderTestRepository orderTestRepository;
    private final TestResultRepository testResultRepository;
    private final ResultDetailRepository resultDetailRepository;
    private final OrganizationService organizationService;
    private final ObjectMapper objectMapper;
    private final ApplicationEventPublisher eventPublisher;
    private final AuditService auditService;

    public ReportService(
            ReportRepository reportRepository,
            ReportResultSnapshotRepository snapshotRepository,
            TestOrderRepository testOrderRepository,
            OrderTestRepository orderTestRepository,
            TestResultRepository testResultRepository,
            ResultDetailRepository resultDetailRepository,
            OrganizationService organizationService,
            ObjectMapper objectMapper,
            ApplicationEventPublisher eventPublisher,
            AuditService auditService) {

        this.reportRepository = reportRepository;
        this.snapshotRepository = snapshotRepository;
        this.testOrderRepository = testOrderRepository;
        this.orderTestRepository = orderTestRepository;
        this.testResultRepository = testResultRepository;
        this.resultDetailRepository = resultDetailRepository;
        this.organizationService = organizationService;
        this.objectMapper = objectMapper;
        this.eventPublisher = eventPublisher;
        this.auditService = auditService;
    }

    @Transactional
    public ReportResponse generateReport(
            Long organizationId,
            Long orderId) {

        organizationService.verifyOrganizationAdmin(organizationId);

        testOrderRepository.findByIdAndOrganizationId(
                orderId,
                organizationId
        ).orElseThrow(() ->
                new IllegalStateException("Test order was not found."));

        List<OrderTest> orderTests =
                orderTestRepository.findAllByOrderIdAndOrganizationId(
                        orderId,
                        organizationId
                );

        if (orderTests.isEmpty()) {
            throw new IllegalStateException(
                    "Report cannot be generated because the order has no tests.");
        }

        List<Report> existingReports =
                reportRepository
                        .findAllByOrganizationIdAndOrderIdOrderByVersionDesc(
                                organizationId,
                                orderId
                        );

        for (Report existingReport : existingReports) {
            if ("DRAFT".equals(existingReport.getStatus())) {
                throw new IllegalStateException(
                        "A draft report already exists for this order.");
            }
        }

        List<TestResult> verifiedResults = new ArrayList<>();

        for (OrderTest orderTest : orderTests) {

            TestResult testResult = testResultRepository
                    .findByOrganizationIdAndOrderTestId(
                            organizationId,
                            orderTest.getId()
                    )
                    .orElseThrow(() ->
                            new IllegalStateException(
                                    "Report cannot be generated. A test result is missing for: "
                                            + orderTest.getTestNameSnapshot()));

            if (!"VERIFIED".equals(testResult.getResultStatus())) {
                throw new IllegalStateException(
                        "Report cannot be generated. Result is not VERIFIED for: "
                                + orderTest.getTestNameSnapshot());
            }

            verifiedResults.add(testResult);
        }

        Integer nextVersion = existingReports.isEmpty()
                ? 1
                : existingReports.get(0).getVersion() + 1;

        Report report = new Report();
        report.setOrganizationId(organizationId);
        report.setOrderId(orderId);
        report.setVersion(nextVersion);
        report.setStatus("DRAFT");

        Report savedReport = reportRepository.save(report);

        List<ReportResultSnapshot> snapshots = new ArrayList<>();

        for (int i = 0; i < orderTests.size(); i++) {

            OrderTest orderTest = orderTests.get(i);
            TestResult testResult = verifiedResults.get(i);

            List<ResultDetail> details =
                    resultDetailRepository
                            .findAllByTestResultIdAndOrganizationId(
                                    testResult.getId(),
                                    organizationId
                            );

            ReportResultSnapshot snapshot =
                    new ReportResultSnapshot();

            snapshot.setOrganizationId(organizationId);
            snapshot.setOrderId(orderId);
            snapshot.setReportId(savedReport.getId());
            snapshot.setOrderTestId(orderTest.getId());
            snapshot.setTestNameSnapshot(
                    orderTest.getTestNameSnapshot()
            );
            snapshot.setResultPayload(
                    createResultPayload(testResult, details)
            );

            snapshots.add(snapshot);
        }

        List<ReportResultSnapshot> savedSnapshots =
                snapshotRepository.saveAll(snapshots);

        return mapToResponse(savedReport, savedSnapshots);
    }

    @Transactional
    public ReportResponse releaseReport(
            Long organizationId,
            Long reportId) {

        organizationService.verifyOrganizationAdmin(organizationId);

        Report report = reportRepository
                .findByIdAndOrganizationId(
                        reportId,
                        organizationId
                )
                .orElseThrow(() ->
                        new IllegalStateException("Report was not found."));

        if (!"DRAFT".equals(report.getStatus())) {
            throw new IllegalStateException(
                    "Only DRAFT reports can be released.");
        }

        List<Report> existingReports =
                reportRepository
                        .findAllByOrganizationIdAndOrderIdOrderByVersionDesc(
                                organizationId,
                                report.getOrderId()
                        );

        for (Report existingReport : existingReports) {

            if ("RELEASED".equals(existingReport.getStatus())) {
                existingReport.setStatus("SUPERSEDED");
                reportRepository.save(existingReport);
            }
        }

        report.setStatus("RELEASED");
        report.setReleasedBy(
                getAuthenticatedUserId()
        );
        report.setReleasedAt(LocalDateTime.now());

        Report releasedReport = reportRepository.save(report);

        var oldValues = objectMapper.createObjectNode();
        oldValues.put("status", "DRAFT");

        var newValues = objectMapper.createObjectNode();
        newValues.put("status", "RELEASED");

        auditService.record(
                organizationId,
                "REPORT_RELEASED",
                "REPORT",
                releasedReport.getId(),
                oldValues,
                newValues,
                null
        );

        eventPublisher.publishEvent(
                new ReportReleasedEvent(
                        organizationId,
                        releasedReport.getId(),
                        releasedReport.getOrderId()
                )
        );

        List<ReportResultSnapshot> snapshots =
                snapshotRepository
                        .findAllByOrganizationIdAndReportIdOrderByIdAsc(
                                organizationId,
                                reportId
                        );

        return mapToResponse(releasedReport, snapshots);
    }

    @Transactional(readOnly = true)
    public ReportResponse getReport(
            Long organizationId,
            Long reportId) {

        organizationService.verifyOrganizationAdmin(organizationId);

        Report report = reportRepository
                .findByIdAndOrganizationId(
                        reportId,
                        organizationId
                )
                .orElseThrow(() ->
                        new IllegalStateException("Report was not found."));

        List<ReportResultSnapshot> snapshots =
                snapshotRepository
                        .findAllByOrganizationIdAndReportIdOrderByIdAsc(
                                organizationId,
                                reportId
                        );

        return mapToResponse(report, snapshots);
    }

    @Transactional(readOnly = true)
    public List<ReportResponse> getReportsForOrder(
            Long organizationId,
            Long orderId) {

        organizationService.verifyOrganizationAdmin(organizationId);

        testOrderRepository.findByIdAndOrganizationId(
                orderId,
                organizationId
        ).orElseThrow(() ->
                new IllegalStateException("Test order was not found."));

        List<Report> reports =
                reportRepository
                        .findAllByOrganizationIdAndOrderIdOrderByVersionDesc(
                                organizationId,
                                orderId
                        );

        List<ReportResponse> responses = new ArrayList<>();

        for (Report report : reports) {

            List<ReportResultSnapshot> snapshots =
                    snapshotRepository
                            .findAllByOrganizationIdAndReportIdOrderByIdAsc(
                                    organizationId,
                                    report.getId()
                            );

            responses.add(mapToResponse(report, snapshots));
        }

        return responses;
    }

    private String createResultPayload(
            TestResult testResult,
            List<ResultDetail> details) {

        Map<String, Object> payload = new LinkedHashMap<>();

        payload.put("resultId", testResult.getId());
        payload.put("organizationId", testResult.getOrganizationId());
        payload.put("orderTestId", testResult.getOrderTestId());
        payload.put("resultStatus", testResult.getResultStatus());
        payload.put("enteredBy", testResult.getEnteredBy());
        payload.put("verifiedBy", testResult.getVerifiedBy());
        payload.put("verifiedAt", testResult.getVerifiedAt());

        List<Map<String, Object>> parameters = new ArrayList<>();

        for (ResultDetail detail : details) {

            Map<String, Object> parameter = new LinkedHashMap<>();

            parameter.put("parameterCode", detail.getParameterCode());
            parameter.put("parameterName", detail.getParameterName());
            parameter.put("resultValue", detail.getResultValue());
            parameter.put("unit", detail.getUnit());
            parameter.put("referenceRange", detail.getReferenceRange());
            parameter.put("flag", detail.getFlag());

            parameters.add(parameter);
        }

        payload.put("parameters", parameters);

        try {
            return objectMapper.writeValueAsString(payload);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException(
                    "Unable to create report result snapshot.",
                    exception
            );
        }
    }

    private Long getAuthenticatedUserId() {

        org.springframework.security.core.Authentication authentication =
                org.springframework.security.core.context.SecurityContextHolder
                        .getContext()
                        .getAuthentication();

        if (authentication == null
                || !(authentication.getPrincipal()
                        instanceof org.springframework.security.oauth2.jwt.Jwt)) {

            throw new com.diagnosticlab.common.exception.OrganizationAccessDeniedException(
                    "Authentication is required."
            );
        }

        org.springframework.security.oauth2.jwt.Jwt jwt =
                (org.springframework.security.oauth2.jwt.Jwt)
                        authentication.getPrincipal();

        return Long.valueOf(jwt.getSubject());
    }

    private ReportResponse mapToResponse(
            Report report,
            List<ReportResultSnapshot> snapshots) {

        ReportResponse response = new ReportResponse();

        response.setId(report.getId());
        response.setOrganizationId(report.getOrganizationId());
        response.setOrderId(report.getOrderId());
        response.setVersion(report.getVersion());
        response.setStatus(report.getStatus());
        response.setReleasedBy(report.getReleasedBy());
        response.setReleasedAt(report.getReleasedAt());
        response.setCreatedAt(report.getCreatedAt());

        List<ReportResultSnapshotResponse> results = new ArrayList<>();

        for (ReportResultSnapshot snapshot : snapshots) {

            ReportResultSnapshotResponse snapshotResponse =
                    new ReportResultSnapshotResponse();

            snapshotResponse.setId(snapshot.getId());
            snapshotResponse.setOrderTestId(snapshot.getOrderTestId());
            snapshotResponse.setTestNameSnapshot(
                    snapshot.getTestNameSnapshot()
            );
            snapshotResponse.setResultPayload(
                    snapshot.getResultPayload()
            );
            snapshotResponse.setCreatedAt(snapshot.getCreatedAt());

            results.add(snapshotResponse);
        }

        response.setResults(results);

        return response;
    }
}
