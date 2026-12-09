
package com.diagnosticlab.result.domain;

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
    name = "result_details",
    uniqueConstraints = {
        @UniqueConstraint(
            name = "uk_result_details_parameter",
            columnNames = {
                "organization_id",
                "test_result_id",
                "parameter_code"
            }
        ),
        @UniqueConstraint(
            name = "uk_result_details_org_id",
            columnNames = {"organization_id", "id"}
        )
    }
)
public class ResultDetail {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "organization_id", nullable = false)
    private Long organizationId;

    @Column(name = "test_result_id", nullable = false)
    private Long testResultId;

    @Column(name = "parameter_code", nullable = false, length = 50)
    private String parameterCode;

    @Column(name = "parameter_name", nullable = false, length = 100)
    private String parameterName;

    @Column(name = "result_value", nullable = false, length = 100)
    private String resultValue;

    @Column(name = "unit", length = 30)
    private String unit;

    @Column(name = "reference_range", length = 100)
    private String referenceRange;

    @Column(name = "flag", length = 20)
    private String flag;

    @Column(
        name = "created_at",
        nullable = false,
        insertable = false,
        updatable = false
    )
    private LocalDateTime createdAt;

    public ResultDetail() {
    }

    public Long getId() {
        return id;
    }

    public Long getOrganizationId() {
        return organizationId;
    }

    public Long getTestResultId() {
        return testResultId;
    }

    public String getParameterCode() {
        return parameterCode;
    }

    public String getParameterName() {
        return parameterName;
    }

    public String getResultValue() {
        return resultValue;
    }

    public String getUnit() {
        return unit;
    }

    public String getReferenceRange() {
        return referenceRange;
    }

    public String getFlag() {
        return flag;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setOrganizationId(Long organizationId) {
        this.organizationId = organizationId;
    }

    public void setTestResultId(Long testResultId) {
        this.testResultId = testResultId;
    }

    public void setParameterCode(String parameterCode) {
        this.parameterCode = parameterCode;
    }

    public void setParameterName(String parameterName) {
        this.parameterName = parameterName;
    }

    public void setResultValue(String resultValue) {
        this.resultValue = resultValue;
    }

    public void setUnit(String unit) {
        this.unit = unit;
    }

    public void setReferenceRange(String referenceRange) {
        this.referenceRange = referenceRange;
    }

    public void setFlag(String flag) {
        this.flag = flag;
    }
}
