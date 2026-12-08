
package com.diagnosticlab.order.domain;

import java.math.BigDecimal;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "order_tests")
public class OrderTest {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "organization_id", nullable = false)
    private Long organizationId;

    @Column(name = "order_id", nullable = false)
    private Long orderId;

    @Column(name = "test_id", nullable = false)
    private Long testId;

    @Column(name = "test_name_snapshot", nullable = false)
    private String testNameSnapshot;

    @Column(name = "unit_price", nullable = false, precision = 12, scale = 2)
    private BigDecimal unitPrice;

    @Column(name = "quantity", nullable = false)
    private Integer quantity = 1;

    @Column(name = "subtotal", nullable = false, precision = 12, scale = 2)
    private BigDecimal subtotal;

    @Column(name = "status", nullable = false)
    private String status = "PENDING";

    public OrderTest() {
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

    public Long getTestId() {
        return testId;
    }

    public String getTestNameSnapshot() {
        return testNameSnapshot;
    }

    public BigDecimal getUnitPrice() {
        return unitPrice;
    }

    public Integer getQuantity() {
        return quantity;
    }

    public BigDecimal getSubtotal() {
        return subtotal;
    }

    public String getStatus() {
        return status;
    }

    public void setOrganizationId(Long organizationId) {
        this.organizationId = organizationId;
    }

    public void setOrderId(Long orderId) {
        this.orderId = orderId;
    }

    public void setTestId(Long testId) {
        this.testId = testId;
    }

    public void setTestNameSnapshot(String testNameSnapshot) {
        this.testNameSnapshot = testNameSnapshot;
    }

    public void setUnitPrice(BigDecimal unitPrice) {
        this.unitPrice = unitPrice;
    }

    public void setQuantity(Integer quantity) {
        this.quantity = quantity;
    }

    public void setSubtotal(BigDecimal subtotal) {
        this.subtotal = subtotal;
    }

    public void setStatus(String status) {
        this.status = status;
    }
}
