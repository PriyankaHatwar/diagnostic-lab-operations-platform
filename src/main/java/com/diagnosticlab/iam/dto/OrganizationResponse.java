
package com.diagnosticlab.iam.dto;

import java.time.LocalDateTime;

public class OrganizationResponse {

    private Long id;
    private String name;
    private String code;
    private String email;
    private String phone;
    private String status;
    private LocalDateTime createdAt;

    public OrganizationResponse() {
    }

    public OrganizationResponse(
            Long id,
            String name,
            String code,
            String email,
            String phone,
            String status,
            LocalDateTime createdAt) {

        this.id = id;
        this.name = name;
        this.code = code;
        this.email = email;
        this.phone = phone;
        this.status = status;
        this.createdAt = createdAt;
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getCode() {
        return code;
    }

    public String getEmail() {
        return email;
    }

    public String getPhone() {
        return phone;
    }

    public String getStatus() {
        return status;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
