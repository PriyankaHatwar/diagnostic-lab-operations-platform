
package com.diagnosticlab.report.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.diagnosticlab.report.dto.ReportResponse;
import com.diagnosticlab.report.service.ReportService;

@RestController
@RequestMapping("/api/v1/organizations/{organizationId}")
public class ReportController {

    private final ReportService reportService;

    public ReportController(ReportService reportService) {
        this.reportService = reportService;
    }

    @PostMapping("/orders/{orderId}/reports")
    public ResponseEntity<ReportResponse> generateReport(
            @PathVariable Long organizationId,
            @PathVariable Long orderId) {

        ReportResponse response = reportService.generateReport(
                organizationId,
                orderId
        );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    @GetMapping("/orders/{orderId}/reports")
    public ResponseEntity<List<ReportResponse>> getReportsForOrder(
            @PathVariable Long organizationId,
            @PathVariable Long orderId) {

        List<ReportResponse> response =
                reportService.getReportsForOrder(
                        organizationId,
                        orderId
                );

        return ResponseEntity.ok(response);
    }

    @GetMapping("/reports/{reportId}")
    public ResponseEntity<ReportResponse> getReport(
            @PathVariable Long organizationId,
            @PathVariable Long reportId) {

        ReportResponse response = reportService.getReport(
                organizationId,
                reportId
        );

        return ResponseEntity.ok(response);
    }

    @PatchMapping("/reports/{reportId}/release")
    public ResponseEntity<ReportResponse> releaseReport(
            @PathVariable Long organizationId,
            @PathVariable Long reportId) {

        ReportResponse response = reportService.releaseReport(
                organizationId,
                reportId
        );

        return ResponseEntity.ok(response);
    }
}
