
package com.diagnosticlab.reporting.dto;

import java.math.BigDecimal;

public class BranchAnalyticsResponse {

    private Long branchId;
    private String branchName;
    private Long totalOrders;
    private BigDecimal totalRevenue;
    private Long totalSamples;

    public BranchAnalyticsResponse(
            Long branchId,
            String branchName,
            Long totalOrders,
            BigDecimal totalRevenue,
            Long totalSamples) {

        this.branchId = branchId;
        this.branchName = branchName;
        this.totalOrders = totalOrders;
        this.totalRevenue = totalRevenue;
        this.totalSamples = totalSamples;
    }

    public Long getBranchId() {
        return branchId;
    }

    public String getBranchName() {
        return branchName;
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
}
