
package com.diagnosticlab.reporting.controller;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.diagnosticlab.reporting.dto.BranchAnalyticsResponse;
import com.diagnosticlab.reporting.dto.DashboardSummaryResponse;
import com.diagnosticlab.reporting.dto.OrderAnalyticsResponse;
import com.diagnosticlab.reporting.dto.ReportAnalyticsResponse;
import com.diagnosticlab.reporting.dto.SampleAnalyticsResponse;
import com.diagnosticlab.reporting.service.ReportingService;

@RestController
@RequestMapping("/api/v1/organizations/{organizationId}/analytics")
public class ReportingController {

    private final ReportingService reportingService;

    public ReportingController(ReportingService reportingService) {
        this.reportingService = reportingService;
    }

    @GetMapping("/dashboard")
    public ResponseEntity<DashboardSummaryResponse> getDashboardSummary(
            @PathVariable Long organizationId,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            LocalDateTime startDate,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            LocalDateTime endDate) {

        return ResponseEntity.ok(
                reportingService.getDashboardSummary(
                        organizationId, startDate, endDate));
    }

    @GetMapping("/orders")
    public ResponseEntity<OrderAnalyticsResponse> getOrderAnalytics(
            @PathVariable Long organizationId,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            LocalDateTime startDate,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            LocalDateTime endDate) {

        return ResponseEntity.ok(
                reportingService.getOrderAnalytics(
                        organizationId, startDate, endDate));
    }

    @GetMapping("/samples")
    public ResponseEntity<SampleAnalyticsResponse> getSampleAnalytics(
            @PathVariable Long organizationId,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            LocalDateTime startDate,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            LocalDateTime endDate) {

        return ResponseEntity.ok(
                reportingService.getSampleAnalytics(
                        organizationId, startDate, endDate));
    }

    @GetMapping("/reports")
    public ResponseEntity<ReportAnalyticsResponse> getReportAnalytics(
            @PathVariable Long organizationId,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            LocalDateTime startDate,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            LocalDateTime endDate) {

        return ResponseEntity.ok(
                reportingService.getReportAnalytics(
                        organizationId, startDate, endDate));
    }

    @GetMapping("/branches")
    public ResponseEntity<List<BranchAnalyticsResponse>> getBranchAnalytics(
            @PathVariable Long organizationId,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            LocalDateTime startDate,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            LocalDateTime endDate) {

        return ResponseEntity.ok(
                reportingService.getBranchAnalytics(
                        organizationId, startDate, endDate));
    }
}
