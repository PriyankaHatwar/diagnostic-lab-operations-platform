
package com.diagnosticlab.patient.repository;

import com.diagnosticlab.patient.domain.Patient;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PatientRepository extends JpaRepository<Patient, Long> {

    boolean existsByOrganizationIdAndPatientCode(
        Long organizationId,
        String patientCode
    );

    Optional<Patient> findByIdAndOrganizationId(
        Long id,
        Long organizationId
    );

    List<Patient> findAllByOrganizationId(Long organizationId);
}
