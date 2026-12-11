
package com.diagnosticlab.reporting.dto;

import java.util.Map;

public class OrderAnalyticsResponse {

    private Long totalOrders;
    private Map<String, Long> statusBreakdown;

    public OrderAnalyticsResponse(
            Long totalOrders,
            Map<String, Long> statusBreakdown) {

        this.totalOrders = totalOrders;
        this.statusBreakdown = statusBreakdown;
    }

    public Long getTotalOrders() {
        return totalOrders;
    }

    public Map<String, Long> getStatusBreakdown() {
        return statusBreakdown;
    }
}
