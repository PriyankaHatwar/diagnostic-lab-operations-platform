
package com.diagnosticlab.report.dto;

import java.time.LocalDateTime;
import java.util.List;

public class ReportResponse {

    private Long id;
    private Long organizationId;
    private Long orderId;
    private Integer version;
    private String status;
    private Long releasedBy;
    private LocalDateTime releasedAt;
    private LocalDateTime createdAt;
    private List<ReportResultSnapshotResponse> results;

    public ReportResponse() {
    }

    public Long getId() {
        return id;
    }

    public Long getOrganizationId() {
        return organizationId;
    }

    public Long getOrderId() {
        return orderId;
    }

    public Integer getVersion() {
        return version;
    }

    public String getStatus() {
        return status;
    }

    public Long getReleasedBy() {
        return releasedBy;
    }

    public LocalDateTime getReleasedAt() {
        return releasedAt;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public List<ReportResultSnapshotResponse> getResults() {
        return results;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public void setOrganizationId(Long organizationId) {
        this.organizationId = organizationId;
    }

    public void setOrderId(Long orderId) {
        this.orderId = orderId;
    }

    public void setVersion(Integer version) {
        this.version = version;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public void setReleasedBy(Long releasedBy) {
        this.releasedBy = releasedBy;
    }

    public void setReleasedAt(LocalDateTime releasedAt) {
        this.releasedAt = releasedAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public void setResults(List<ReportResultSnapshotResponse> results) {
        this.results = results;
    }
}
