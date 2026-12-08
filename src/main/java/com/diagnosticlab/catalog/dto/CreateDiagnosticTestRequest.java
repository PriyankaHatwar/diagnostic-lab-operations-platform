package com.diagnosticlab.catalog.dto;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record CreateDiagnosticTestRequest(

    @NotBlank(message = "Test code is required")
    @Size(max = 50, message = "Test code must not exceed 50 characters")
    String testCode,

    @NotBlank(message = "Test name is required")
    @Size(max = 150, message = "Test name must not exceed 150 characters")
    String testName,

    @Size(max = 500, message = "Description must not exceed 500 characters")
    String description,

    @NotNull(message = "Price is required")
    @DecimalMin(value = "0.00", message = "Price cannot be negative")
    BigDecimal price,

    @NotBlank(message = "Sample type is required")
    @Size(max = 50, message = "Sample type must not exceed 50 characters")
    String sampleType,

    @NotNull(message = "Turnaround time is required")
    @Positive(message = "Turnaround time must be greater than zero")
    Integer turnaroundTimeHours

) {
}