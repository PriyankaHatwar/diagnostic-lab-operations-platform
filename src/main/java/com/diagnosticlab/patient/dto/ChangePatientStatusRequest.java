package com.diagnosticlab.patient.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record ChangePatientStatusRequest(

    @NotBlank
    @Pattern(regexp = "ACTIVE|INACTIVE")
    String status

) {
}