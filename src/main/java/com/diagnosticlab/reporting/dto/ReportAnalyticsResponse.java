
package com.diagnosticlab.reporting.dto;

import java.util.Map;

public class ReportAnalyticsResponse {

    private Map<String, Long> statusBreakdown;

    public ReportAnalyticsResponse(
            Map<String, Long> statusBreakdown) {

        this.statusBreakdown = statusBreakdown;
    }

    public Map<String, Long> getStatusBreakdown() {
        return statusBreakdown;
    }
}
