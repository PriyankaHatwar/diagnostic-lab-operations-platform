
package com.diagnosticlab.result.domain;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "result_history")
public class ResultHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "organization_id", nullable = false)
    private Long organizationId;

    @Column(name = "test_result_id", nullable = false)
    private Long testResultId;

    @Column(name = "old_result_payload", columnDefinition = "json")
    private String oldResultPayload;

    @Column(
        name = "new_result_payload",
        nullable = false,
        columnDefinition = "json"
    )
    private String newResultPayload;

    @Column(name = "change_reason", nullable = false, length = 500)
    private String changeReason;

    @Column(name = "changed_by", nullable = false)
    private Long changedBy;

    @Column(
        name = "changed_at",
        nullable = false,
        insertable = false,
        updatable = false
    )
    private LocalDateTime changedAt;

    public ResultHistory() {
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

    public String getOldResultPayload() {
        return oldResultPayload;
    }

    public String getNewResultPayload() {
        return newResultPayload;
    }

    public String getChangeReason() {
        return changeReason;
    }

    public Long getChangedBy() {
        return changedBy;
    }

    public LocalDateTime getChangedAt() {
        return changedAt;
    }

    public void setOrganizationId(Long organizationId) {
        this.organizationId = organizationId;
    }

    public void setTestResultId(Long testResultId) {
        this.testResultId = testResultId;
    }

    public void setOldResultPayload(String oldResultPayload) {
        this.oldResultPayload = oldResultPayload;
    }

    public void setNewResultPayload(String newResultPayload) {
        this.newResultPayload = newResultPayload;
    }

    public void setChangeReason(String changeReason) {
        this.changeReason = changeReason;
    }

    public void setChangedBy(Long changedBy) {
        this.changedBy = changedBy;
    }
}
