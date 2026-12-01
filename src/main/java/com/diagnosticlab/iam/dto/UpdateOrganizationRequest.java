package com.diagnosticlab.iam.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class UpdateOrganizationRequest {

    @NotBlank(message = "Organization name is required.")
    @Size(max = 150, message = "Organization name cannot exceed 150 characters.")
    private String name;

    @Email(message = "Please provide a valid email address.")
    @Size(max = 254, message = "Email cannot exceed 254 characters.")
    private String email;

    @Size(max = 20, message = "Phone number cannot exceed 20 characters.")
    private String phone;

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }
}