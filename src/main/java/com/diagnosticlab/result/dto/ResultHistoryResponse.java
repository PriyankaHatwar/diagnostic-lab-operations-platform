
package com.diagnosticlab.result.dto;

import java.time.LocalDateTime;

public class ResultHistoryResponse {

    private Long id;
    private Long testResultId;
    private String oldResultPayload;
    private String newResultPayload;
    private String changeReason;
    private Long changedBy;
    private LocalDateTime changedAt;

    public ResultHistoryResponse() {
    }

    public ResultHistoryResponse(
            Long id,
            Long testResultId,
            String oldResultPayload,
            String newResultPayload,
            String changeReason,
            Long changedBy,
            LocalDateTime changedAt) {

        this.id = id;
        this.testResultId = testResultId;
        this.oldResultPayload = oldResultPayload;
        this.newResultPayload = newResultPayload;
        this.changeReason = changeReason;
        this.changedBy = changedBy;
        this.changedAt = changedAt;
    }

    public Long getId() {
        return id;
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
}
