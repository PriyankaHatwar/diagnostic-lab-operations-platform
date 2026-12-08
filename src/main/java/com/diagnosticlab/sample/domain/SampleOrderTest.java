
package com.diagnosticlab.sample.domain;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(name = "sample_order_tests", uniqueConstraints = {
    @UniqueConstraint(
        name = "uk_sample_order_tests",
        columnNames = {"organization_id", "sample_id", "order_test_id"}
    )
})
public class SampleOrderTest {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "organization_id", nullable = false)
    private Long organizationId;

    @Column(name = "order_id", nullable = false)
    private Long orderId;

    @Column(name = "sample_id", nullable = false)
    private Long sampleId;

    @Column(name = "order_test_id", nullable = false)
    private Long orderTestId;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    public SampleOrderTest() {
    }

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
    }

    public Long getId() {
        return id;
    }

    public Long getOrganizationId() {
        return organizationId;
    }

    public void setOrganizationId(Long organizationId) {
        this.organizationId = organizationId;
    }

    public Long getOrderId() {
        return orderId;
    }

    public void setOrderId(Long orderId) {
        this.orderId = orderId;
    }

    public Long getSampleId() {
        return sampleId;
    }

    public void setSampleId(Long sampleId) {
        this.sampleId = sampleId;
    }

    public Long getOrderTestId() {
        return orderTestId;
    }

    public void setOrderTestId(Long orderTestId) {
        this.orderTestId = orderTestId;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
