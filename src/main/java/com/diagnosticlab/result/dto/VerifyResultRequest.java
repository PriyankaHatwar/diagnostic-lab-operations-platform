package com.diagnosticlab.result.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class VerifyResultRequest {

    @NotBlank(message = "Verification reason is required.")
    @Size(max = 500, message = "Verification reason cannot exceed 500 characters.")
    private String reason;

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }
}