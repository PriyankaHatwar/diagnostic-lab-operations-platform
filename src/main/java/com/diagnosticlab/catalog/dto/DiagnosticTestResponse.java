package com.diagnosticlab.catalog.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record DiagnosticTestResponse(

    Long id,
    Long organizationId,
    String testCode,
    String testName,
    String description,
    BigDecimal price,
    String sampleType,
    Integer turnaroundTimeHours,
    String status,
    LocalDateTime createdAt,
    LocalDateTime updatedAt

) {
}