
package com.diagnosticlab.result.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class ResultParameterRequest {

    @NotBlank
    @Size(max = 50)
    private String parameterCode;

    @NotBlank
    @Size(max = 100)
    private String parameterName;

    @NotBlank
    @Size(max = 100)
    private String resultValue;

    @Size(max = 30)
    private String unit;

    @Size(max = 100)
    private String referenceRange;

    @Size(max = 20)
    private String flag;

    public ResultParameterRequest() {
    }

    public String getParameterCode() {
        return parameterCode;
    }

    public String getParameterName() {
        return parameterName;
    }

    public String getResultValue() {
        return resultValue;
    }

    public String getUnit() {
        return unit;
    }

    public String getReferenceRange() {
        return referenceRange;
    }

    public String getFlag() {
        return flag;
    }

    public void setParameterCode(String parameterCode) {
        this.parameterCode = parameterCode;
    }

    public void setParameterName(String parameterName) {
        this.parameterName = parameterName;
    }

    public void setResultValue(String resultValue) {
        this.resultValue = resultValue;
    }

    public void setUnit(String unit) {
        this.unit = unit;
    }

    public void setReferenceRange(String referenceRange) {
        this.referenceRange = referenceRange;
    }

    public void setFlag(String flag) {
        this.flag = flag;
    }
}
