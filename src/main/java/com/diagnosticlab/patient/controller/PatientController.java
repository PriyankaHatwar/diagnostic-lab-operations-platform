
package com.diagnosticlab.patient.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import com.diagnosticlab.patient.dto.ChangePatientStatusRequest;
import com.diagnosticlab.patient.dto.CreatePatientRequest;
import com.diagnosticlab.patient.dto.UpdatePatientRequest;
import com.diagnosticlab.patient.dto.PatientResponse;
import com.diagnosticlab.patient.service.PatientService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/organizations/{organizationId}/patients")
public class PatientController {

    private final PatientService patientService;

    public PatientController(PatientService patientService) {
        this.patientService = patientService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PatientResponse createPatient(
        @PathVariable Long organizationId,
        @Valid @RequestBody CreatePatientRequest request
    ) {
        return patientService.createPatient(organizationId, request);
    }

    @GetMapping("/{patientId}")
    public PatientResponse getPatient(
        @PathVariable Long organizationId,
        @PathVariable Long patientId
    ) {
        return patientService.getPatient(organizationId, patientId);
    }

    @GetMapping
    public List<PatientResponse> getPatients(
        @PathVariable Long organizationId
    ) {
        return patientService.getPatients(organizationId);
    }

    @PutMapping("/{patientId}")
    public PatientResponse updatePatient(
        @PathVariable Long organizationId,
        @PathVariable Long patientId,
        @Valid @RequestBody UpdatePatientRequest request
    ) {
        return patientService.updatePatient(
            organizationId,
            patientId,
            request
        );
    }

    @PatchMapping("/{patientId}/status")
    public PatientResponse updatePatientStatus(
        @PathVariable Long organizationId,
        @PathVariable Long patientId,
        @Valid @RequestBody ChangePatientStatusRequest request
    ) {
        return patientService.updatePatientStatus(
            organizationId,
            patientId,
            request
        );
    }
}
