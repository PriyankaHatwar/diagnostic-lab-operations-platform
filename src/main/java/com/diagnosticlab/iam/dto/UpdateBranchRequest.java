
package com.diagnosticlab.iam.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public class UpdateBranchRequest {

    @NotBlank(message = "Branch name is required.")
    @Size(max = 150, message = "Branch name cannot exceed 150 characters.")
    private String name;

    @NotBlank(message = "Branch code is required.")
    @Size(max = 50, message = "Branch code cannot exceed 50 characters.")
    @Pattern(
        regexp = "^[A-Za-z0-9_-]+$",
        message = "Branch code can contain only letters, numbers, underscores and hyphens."
    )
    private String code;

    @Size(max = 200, message = "Address line 1 cannot exceed 200 characters.")
    private String addressLine1;

    @Size(max = 200, message = "Address line 2 cannot exceed 200 characters.")
    private String addressLine2;

    @NotBlank(message = "City is required.")
    @Size(max = 100, message = "City cannot exceed 100 characters.")
    private String city;

    @NotBlank(message = "State is required.")
    @Size(max = 100, message = "State cannot exceed 100 characters.")
    private String state;

    @Pattern(
        regexp = "^[0-9]{6}$",
        message = "Pincode must contain exactly 6 digits."
    )
    private String pincode;

    @Pattern(
        regexp = "^(ACTIVE|INACTIVE)$",
        message = "Status must be ACTIVE or INACTIVE."
    )
    private String status;

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getAddressLine1() {
        return addressLine1;
    }

    public void setAddressLine1(String addressLine1) {
        this.addressLine1 = addressLine1;
    }

    public String getAddressLine2() {
        return addressLine2;
    }

    public void setAddressLine2(String addressLine2) {
        this.addressLine2 = addressLine2;
    }

    public String getCity() {
        return city;
    }

    public void setCity(String city) {
        this.city = city;
    }

    public String getState() {
        return state;
    }

    public void setState(String state) {
        this.state = state;
    }

    public String getPincode() {
        return pincode;
    }

    public void setPincode(String pincode) {
        this.pincode = pincode;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }
}
