
package com.diagnosticlab.patient.dto;

import java.time.LocalDate;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Size;

public record UpdatePatientRequest(

		@NotBlank @Size(max = 100) String firstName,

		@Size(max = 100) String lastName,

		@Past LocalDate dateOfBirth,

		@Size(max = 20) String gender,

		@Size(max = 20) String phone,

		@Email @Size(max = 150) String email,

		@Size(max = 500) String address

) {
}
