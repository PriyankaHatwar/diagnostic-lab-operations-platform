
package com.diagnosticlab.report.domain;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(
    name = "report_result_snapshots",
    uniqueConstraints = {
        @UniqueConstraint(
            name = "uk_report_snapshot_test",
            columnNames = {
                "organization_id",
                "report_id",
                "order_test_id"
            }
        )
    }
)
public class ReportResultSnapshot {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "organization_id", nullable = false)
    private Long organizationId;

    @Column(name = "order_id", nullable = false)
    private Long orderId;

    @Column(name = "report_id", nullable = false)
    private Long reportId;

    @Column(name = "order_test_id", nullable = false)
    private Long orderTestId;

    @Column(name = "test_name_snapshot", nullable = false, length = 150)
    private String testNameSnapshot;

    @Column(
        name = "result_payload",
        nullable = false,
        columnDefinition = "json"
    )
    private String resultPayload;

    @Column(
        name = "created_at",
        nullable = false,
        insertable = false,
        updatable = false
    )
    private LocalDateTime createdAt;

    public ReportResultSnapshot() {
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

    public Long getReportId() {
        return reportId;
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

    public void setOrganizationId(Long organizationId) {
        this.organizationId = organizationId;
    }

    public void setOrderId(Long orderId) {
        this.orderId = orderId;
    }

    public void setReportId(Long reportId) {
        this.reportId = reportId;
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
}
