
package com.diagnosticlab.result.dto;

import java.time.LocalDateTime;
import java.util.List;

public class ResultResponse {

    private Long id;
    private Long organizationId;
    private Long orderTestId;
    private String resultStatus;
    private Long enteredBy;
    private Long verifiedBy;
    private LocalDateTime verifiedAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private List<ResultParameterRequest> parameters;

    public ResultResponse() {
    }

    public Long getId() {
        return id;
    }

    public Long getOrganizationId() {
        return organizationId;
    }

    public Long getOrderTestId() {
        return orderTestId;
    }

    public String getResultStatus() {
        return resultStatus;
    }

    public Long getEnteredBy() {
        return enteredBy;
    }

    public Long getVerifiedBy() {
        return verifiedBy;
    }

    public LocalDateTime getVerifiedAt() {
        return verifiedAt;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public List<ResultParameterRequest> getParameters() {
        return parameters;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public void setOrganizationId(Long organizationId) {
        this.organizationId = organizationId;
    }

    public void setOrderTestId(Long orderTestId) {
        this.orderTestId = orderTestId;
    }

    public void setResultStatus(String resultStatus) {
        this.resultStatus = resultStatus;
    }

    public void setEnteredBy(Long enteredBy) {
        this.enteredBy = enteredBy;
    }

    public void setVerifiedBy(Long verifiedBy) {
        this.verifiedBy = verifiedBy;
    }

    public void setVerifiedAt(LocalDateTime verifiedAt) {
        this.verifiedAt = verifiedAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }

    public void setParameters(
            List<ResultParameterRequest> parameters) {
        this.parameters = parameters;
    }
}
