
package com.diagnosticlab.sample.dto;

import java.time.LocalDateTime;
import java.util.List;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class CreateSampleRequest {

    @NotNull(message = "Order ID is required")
    private Long orderId;

    @NotBlank(message = "Sample code is required")
    @Size(max = 50, message = "Sample code cannot exceed 50 characters")
    private String sampleCode;

    @NotBlank(message = "Sample type is required")
    @Size(max = 50, message = "Sample type cannot exceed 50 characters")
    private String sampleType;

    @NotNull(message = "Collection timestamp is required")
    private LocalDateTime collectedAt;

    @NotEmpty(message = "At least one order test must be linked")
    private List<@NotNull(message = "Order test ID cannot be null") Long> orderTestIds;

    public CreateSampleRequest() {
    }

    public Long getOrderId() {
        return orderId;
    }

    public void setOrderId(Long orderId) {
        this.orderId = orderId;
    }

    public String getSampleCode() {
        return sampleCode;
    }

    public void setSampleCode(String sampleCode) {
        this.sampleCode = sampleCode;
    }

    public String getSampleType() {
        return sampleType;
    }

    public void setSampleType(String sampleType) {
        this.sampleType = sampleType;
    }

    public LocalDateTime getCollectedAt() {
        return collectedAt;
    }

    public void setCollectedAt(LocalDateTime collectedAt) {
        this.collectedAt = collectedAt;
    }

    public List<Long> getOrderTestIds() {
        return orderTestIds;
    }

    public void setOrderTestIds(List<Long> orderTestIds) {
        this.orderTestIds = orderTestIds;
    }
}
