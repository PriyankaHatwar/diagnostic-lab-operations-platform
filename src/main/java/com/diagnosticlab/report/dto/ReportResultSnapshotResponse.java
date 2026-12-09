
package com.diagnosticlab.report.dto;

import java.time.LocalDateTime;

public class ReportResultSnapshotResponse {

    private Long id;
    private Long orderTestId;
    private String testNameSnapshot;
    private String resultPayload;
    private LocalDateTime createdAt;

    public ReportResultSnapshotResponse() {
    }

    public Long getId() {
        return id;
    }

    public Long getOrderTestId() {
        return orderTestId;
    }

    public String getTestNameSnapshot() {
        return testNameSnapshot;
    }

    public String getResultPayload() {
        return resultPayload;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public void setOrderTestId(Long orderTestId) {
        this.orderTestId = orderTestId;
    }

    public void setTestNameSnapshot(String testNameSnapshot) {
        this.testNameSnapshot = testNameSnapshot;
    }

    public void setResultPayload(String resultPayload) {
        this.resultPayload = resultPayload;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
