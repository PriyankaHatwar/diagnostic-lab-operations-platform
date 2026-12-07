
package com.diagnosticlab.patient.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record PatientResponse(

    Long id,
    Long organizationId,
    String patientCode,
    String firstName,
    String lastName,
    LocalDate dateOfBirth,
    String gender,
    String phone,
    String email,
    String address,
    String status,
    LocalDateTime createdAt,
    LocalDateTime updatedAt

) {
}
