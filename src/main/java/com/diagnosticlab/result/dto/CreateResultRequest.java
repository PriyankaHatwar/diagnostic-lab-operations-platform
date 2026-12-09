
package com.diagnosticlab.result.dto;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

public class CreateResultRequest {

    @NotNull
    private Long sampleId;

    @NotEmpty
    private List<@Valid ResultParameterRequest> parameters;

    public CreateResultRequest() {
    }

    public Long getSampleId() {
        return sampleId;
    }

    public List<ResultParameterRequest> getParameters() {
        return parameters;
    }

    public void setSampleId(Long sampleId) {
        this.sampleId = sampleId;
    }

    public void setParameters(
            List<ResultParameterRequest> parameters) {
        this.parameters = parameters;
    }
}
