
package com.diagnosticlab.iam.dto;

public class SignupResponse {

    private String message;
    private Long organizationId;

    public SignupResponse(String message, Long organizationId) {
        this.message = message;
        this.organizationId = organizationId;
    }

    public String getMessage() {
        return message;
    }

    public Long getOrganizationId() {
        return organizationId;
    }
}
