
package com.diagnosticlab.reporting.dto;

import java.util.Map;

public class SampleAnalyticsResponse {

    private Long totalSamples;
    private Long rejectedSamples;
    private Map<String, Long> statusBreakdown;

    public SampleAnalyticsResponse(
            Long totalSamples,
            Long rejectedSamples,
            Map<String, Long> statusBreakdown) {

        this.totalSamples = totalSamples;
        this.rejectedSamples = rejectedSamples;
        this.statusBreakdown = statusBreakdown;
    }

    public Long getTotalSamples() {
        return totalSamples;
    }

    public Long getRejectedSamples() {
        return rejectedSamples;
    }

    public Map<String, Long> getStatusBreakdown() {
        return statusBreakdown;
    }
}
