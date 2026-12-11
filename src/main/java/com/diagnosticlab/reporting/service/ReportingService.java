
package com.diagnosticlab.reporting.service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.diagnosticlab.iam.service.OrganizationAuthorizationService;
import com.diagnosticlab.reporting.dto.BranchAnalyticsResponse;
import com.diagnosticlab.reporting.dto.DashboardSummaryResponse;
import com.diagnosticlab.reporting.dto.OrderAnalyticsResponse;
import com.diagnosticlab.reporting.dto.ReportAnalyticsResponse;
import com.diagnosticlab.reporting.dto.SampleAnalyticsResponse;
import com.diagnosticlab.reporting.repository.ReportingRepository;

@Service
@Transactional(readOnly = true)
public class ReportingService {

    private final ReportingRepository reportingRepository;
    private final OrganizationAuthorizationService authorizationService;

    public ReportingService(
            ReportingRepository reportingRepository,
            OrganizationAuthorizationService authorizationService) {

        this.reportingRepository = reportingRepository;
        this.authorizationService = authorizationService;
    }

    public DashboardSummaryResponse getDashboardSummary(
            Long organizationId,
            LocalDateTime startDate,
            LocalDateTime endDate) {

        validateAccessAndDates(organizationId, startDate, endDate);

        Long totalOrders = reportingRepository.countOrders(
                organizationId, startDate, endDate);

        BigDecimal totalRevenue = reportingRepository.calculateTotalRevenue(
                organizationId, startDate, endDate);

        Long totalSamples = reportingRepository.countSamples(
                organizationId, startDate, endDate);

        Long releasedReports = reportingRepository.countReleasedReports(
                organizationId, startDate, endDate);

        return new DashboardSummaryResponse(
                totalOrders,
                totalRevenue,
                totalSamples,
                releasedReports);
    }

    public OrderAnalyticsResponse getOrderAnalytics(
            Long organizationId,
            LocalDateTime startDate,
            LocalDateTime endDate) {

        validateAccessAndDates(organizationId, startDate, endDate);

        Long totalOrders = reportingRepository.countOrders(
                organizationId, startDate, endDate);

        Map<String, Long> statusBreakdown = convertToMap(
                reportingRepository.getOrderStatusCounts(
                        organizationId, startDate, endDate));

        return new OrderAnalyticsResponse(
                totalOrders, statusBreakdown);
    }

    public SampleAnalyticsResponse getSampleAnalytics(
            Long organizationId,
            LocalDateTime startDate,
            LocalDateTime endDate) {

        validateAccessAndDates(organizationId, startDate, endDate);

        Long totalSamples = reportingRepository.countSamples(
                organizationId, startDate, endDate);

        Map<String, Long> statusBreakdown = convertToMap(
                reportingRepository.getSampleStatusCounts(
                        organizationId, startDate, endDate));

        Long rejectedSamples =
                statusBreakdown.getOrDefault("REJECTED", 0L);

        return new SampleAnalyticsResponse(
                totalSamples,
                rejectedSamples,
                statusBreakdown);
    }

    public ReportAnalyticsResponse getReportAnalytics(
            Long organizationId,
            LocalDateTime startDate,
            LocalDateTime endDate) {

        validateAccessAndDates(organizationId, startDate, endDate);

        Map<String, Long> statusBreakdown = convertToMap(
                reportingRepository.getReportStatusCounts(
                        organizationId, startDate, endDate));

        return new ReportAnalyticsResponse(statusBreakdown);
    }

    public List<BranchAnalyticsResponse> getBranchAnalytics(
            Long organizationId,
            LocalDateTime startDate,
            LocalDateTime endDate) {

        validateAccessAndDates(organizationId, startDate, endDate);

        Map<Long, BranchMetrics> branchMetrics = new LinkedHashMap<>();

        List<Object[]> orderRows =
                reportingRepository.getBranchOrderAnalytics(
                        organizationId, startDate, endDate);

        for (Object[] row : orderRows) {

            Long branchId = (Long) row[0];
            String branchName = (String) row[1];
            Long totalOrders = (Long) row[2];
            BigDecimal totalRevenue = (BigDecimal) row[3];

            BranchMetrics metrics = branchMetrics.computeIfAbsent(
                    branchId,
                    id -> new BranchMetrics(branchId, branchName));

            metrics.totalOrders = totalOrders;
            metrics.totalRevenue = totalRevenue;
        }

        List<Object[]> sampleRows =
                reportingRepository.getBranchSampleAnalytics(
                        organizationId, startDate, endDate);

        for (Object[] row : sampleRows) {

            Long branchId = (Long) row[0];
            String branchName = (String) row[1];
            Long totalSamples = (Long) row[2];

            BranchMetrics metrics = branchMetrics.computeIfAbsent(
                    branchId,
                    id -> new BranchMetrics(branchId, branchName));

            metrics.totalSamples = totalSamples;
        }

        return branchMetrics.values()
                .stream()
                .map(metrics -> new BranchAnalyticsResponse(
                        metrics.branchId,
                        metrics.branchName,
                        metrics.totalOrders,
                        metrics.totalRevenue,
                        metrics.totalSamples))
                .toList();
    }

    private Map<String, Long> convertToMap(List<Object[]> rows) {

        Map<String, Long> result = new LinkedHashMap<>();

        for (Object[] row : rows) {
            result.put((String) row[0], (Long) row[1]);
        }

        return result;
    }

    private void validateAccessAndDates(
            Long organizationId,
            LocalDateTime startDate,
            LocalDateTime endDate) {

        if (organizationId == null || organizationId <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Valid organization ID is required.");
        }

        if (startDate != null
                && endDate != null
                && startDate.isAfter(endDate)) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Start date cannot be after end date.");
        }

        authorizationService.verifyOrganizationAdmin(organizationId);
    }

    private static class BranchMetrics {

        private final Long branchId;
        private final String branchName;
        private Long totalOrders = 0L;
        private BigDecimal totalRevenue = BigDecimal.ZERO;
        private Long totalSamples = 0L;

        private BranchMetrics(Long branchId, String branchName) {
            this.branchId = branchId;
            this.branchName = branchName;
        }
    }
}
