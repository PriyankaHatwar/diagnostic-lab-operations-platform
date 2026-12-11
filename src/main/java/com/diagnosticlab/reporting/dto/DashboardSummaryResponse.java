
package com.diagnosticlab.reporting.dto;

import java.math.BigDecimal;

public class DashboardSummaryResponse {

    private Long totalOrders;
    private BigDecimal totalRevenue;
    private Long totalSamples;
    private Long releasedReports;

    public DashboardSummaryResponse(
            Long totalOrders,
            BigDecimal totalRevenue,
            Long totalSamples,
            Long releasedReports) {

        this.totalOrders = totalOrders;
        this.totalRevenue = totalRevenue;
        this.totalSamples = totalSamples;
        this.releasedReports = releasedReports;
    }

    public Long getTotalOrders() {
        return totalOrders;
    }

    public BigDecimal getTotalRevenue() {
        return totalRevenue;
    }

    public Long getTotalSamples() {
        return totalSamples;
    }

    public Long getReleasedReports() {
        return releasedReports;
    }
}
