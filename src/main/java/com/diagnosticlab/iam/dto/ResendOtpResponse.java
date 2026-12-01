
package com.diagnosticlab.iam.dto;

public class ResendOtpResponse {

    private final String message;

    public ResendOtpResponse(String message) {
        this.message = message;
    }

    public String getMessage() {
        return message;
    }
}
