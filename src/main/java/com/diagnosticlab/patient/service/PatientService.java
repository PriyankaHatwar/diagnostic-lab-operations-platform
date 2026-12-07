
package com.diagnosticlab.patient.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.diagnosticlab.common.exception.DuplicatePatientCodeException;
import com.diagnosticlab.common.exception.PatientNotFoundException;
import com.diagnosticlab.iam.service.OrganizationService;
import com.diagnosticlab.patient.domain.Patient;
import com.diagnosticlab.patient.dto.ChangePatientStatusRequest;
import com.diagnosticlab.patient.dto.CreatePatientRequest;
import com.diagnosticlab.patient.dto.PatientResponse;
import com.diagnosticlab.patient.dto.UpdatePatientRequest;
import com.diagnosticlab.patient.repository.PatientRepository;

@Service
public class PatientService {

    private final PatientRepository patientRepository;
    private final OrganizationService organizationService;

    public PatientService(
        PatientRepository patientRepository,
        OrganizationService organizationService
    ) {
        this.patientRepository = patientRepository;
        this.organizationService = organizationService;
    }

    @Transactional
    public PatientResponse createPatient(
        Long organizationId,
        CreatePatientRequest request
    ) {
        organizationService.verifyOrganizationAdmin(organizationId);

        if (patientRepository.existsByOrganizationIdAndPatientCode(
            organizationId,
            request.patientCode()
        )) {
            throw new DuplicatePatientCodeException(
                "Patient code already exists in this organization"
            );
        }

        Patient patient = new Patient();

        patient.setOrganizationId(organizationId);
        patient.setPatientCode(request.patientCode());
        patient.setFirstName(request.firstName());
        patient.setLastName(request.lastName());
        patient.setDateOfBirth(request.dateOfBirth());
        patient.setGender(request.gender());
        patient.setPhone(request.phone());
        patient.setEmail(request.email());
        patient.setAddress(request.address());

        Patient savedPatient = patientRepository.save(patient);

        return mapToResponse(savedPatient);
    }

    @Transactional(readOnly = true)
    public PatientResponse getPatient(
        Long organizationId,
        Long patientId
    ) {
        organizationService.verifyOrganizationAdmin(organizationId);

        Patient patient = patientRepository
            .findByIdAndOrganizationId(patientId, organizationId)
            .orElseThrow(() -> new PatientNotFoundException(
                "Patient not found"
            ));

        return mapToResponse(patient);
    }

    @Transactional(readOnly = true)
    public List<PatientResponse> getPatients(Long organizationId) {

        organizationService.verifyOrganizationAdmin(organizationId);

        return patientRepository.findAllByOrganizationId(organizationId)
            .stream()
            .map(this::mapToResponse)
            .toList();
    }

    @Transactional
    public PatientResponse updatePatient(
        Long organizationId,
        Long patientId,
        UpdatePatientRequest request
    ) {
        organizationService.verifyOrganizationAdmin(organizationId);

        Patient patient = patientRepository
            .findByIdAndOrganizationId(patientId, organizationId)
            .orElseThrow(() -> new PatientNotFoundException(
                "Patient not found"
            ));

        patient.setFirstName(request.firstName());
        patient.setLastName(request.lastName());
        patient.setDateOfBirth(request.dateOfBirth());
        patient.setGender(request.gender());
        patient.setPhone(request.phone());
        patient.setEmail(request.email());
        patient.setAddress(request.address());

        Patient updatedPatient = patientRepository.save(patient);

        return mapToResponse(updatedPatient);
    }

    @Transactional
    public PatientResponse updatePatientStatus(
        Long organizationId,
        Long patientId,
        ChangePatientStatusRequest request
    ) {
        organizationService.verifyOrganizationAdmin(organizationId);

        Patient patient = patientRepository
            .findByIdAndOrganizationId(patientId, organizationId)
            .orElseThrow(() -> new PatientNotFoundException(
                "Patient not found"
            ));

        patient.setStatus(request.status());

        Patient updatedPatient = patientRepository.save(patient);

        return mapToResponse(updatedPatient);
    }

    private PatientResponse mapToResponse(Patient patient) {

        return new PatientResponse(
            patient.getId(),
            patient.getOrganizationId(),
            patient.getPatientCode(),
            patient.getFirstName(),
            patient.getLastName(),
            patient.getDateOfBirth(),
            patient.getGender(),
            patient.getPhone(),
            patient.getEmail(),
            patient.getAddress(),
            patient.getStatus(),
            patient.getCreatedAt(),
            patient.getUpdatedAt()
        );
    }
}
