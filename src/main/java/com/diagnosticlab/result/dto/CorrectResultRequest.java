
package com.diagnosticlab.result.dto;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

public class CorrectResultRequest {

    @NotBlank(message = "Correction reason is required.")
    @Size(max = 500, message = "Correction reason cannot exceed 500 characters.")
    private String reason;

    @NotEmpty(message = "At least one result parameter is required.")
    @Valid
    private List<ResultParameterRequest> parameters;

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }

    public List<ResultParameterRequest> getParameters() {
        return parameters;
    }

    public void setParameters(List<ResultParameterRequest> parameters) {
        this.parameters = parameters;
    }
}
