
package com.diagnosticlab.iam.dto;

public class EmailVerificationResult {

    private final boolean success;
    private final String message;

    public EmailVerificationResult(boolean success, String message) {
        this.success = success;
        this.message = message;
    }

    public boolean isSuccess() {
        return success;
    }

    public String getMessage() {
        return message;
    }
}
