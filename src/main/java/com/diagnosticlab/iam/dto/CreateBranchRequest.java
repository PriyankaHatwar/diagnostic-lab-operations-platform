
package com.diagnosticlab.iam.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public class CreateBranchRequest {

    @NotBlank(message = "Branch name is required.")
    @Size(max = 150, message = "Branch name must not exceed 150 characters.")
    private String name;

    @NotBlank(message = "Branch code is required.")
    @Size(max = 50, message = "Branch code must not exceed 50 characters.")
    @Pattern(
        regexp = "^[A-Za-z0-9_-]+$",
        message = "Branch code can contain only letters, numbers, hyphens and underscores."
    )
    private String code;

    @Size(max = 255, message = "Address line 1 must not exceed 255 characters.")
    private String addressLine1;

    @Size(max = 255, message = "Address line 2 must not exceed 255 characters.")
    private String addressLine2;

    @Size(max = 100, message = "City must not exceed 100 characters.")
    private String city;

    @Size(max = 100, message = "State must not exceed 100 characters.")
    private String state;

    @Pattern(
        regexp = "^[0-9]{6}$",
        message = "Pincode must contain exactly 6 digits."
    )
    private String pincode;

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
}
