
package com.diagnosticlab.patient.service;

import com.diagnosticlab.audit.service.AuditService;
import com.diagnosticlab.common.exception.DuplicatePatientCodeException;
import com.diagnosticlab.common.exception.PatientNotFoundException;
import com.diagnosticlab.iam.service.OrganizationService;
import com.diagnosticlab.patient.domain.Patient;
import com.diagnosticlab.patient.dto.ChangePatientStatusRequest;
import com.diagnosticlab.patient.dto.CreatePatientRequest;
import com.diagnosticlab.patient.dto.PatientResponse;
import com.diagnosticlab.patient.dto.UpdatePatientRequest;
import com.diagnosticlab.patient.repository.PatientRepository;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PatientServiceTest {

    @Mock
    private PatientRepository patientRepository;

    @Mock
    private OrganizationService organizationService;

    @Mock
    private AuditService auditService;

    @InjectMocks
    private PatientService patientService;

    @Test
    void shouldCreatePatientSuccessfully() {

        Long organizationId = 1L;

        CreatePatientRequest request = new CreatePatientRequest(
                "PAT-001",
                "Rahul",
                "Sharma",
                LocalDate.of(1995, 5, 10),
                "MALE",
                "9876543210",
                "rahul@example.com",
                "Nashik"
        );

        when(patientRepository.existsByOrganizationIdAndPatientCode(
                organizationId, "PAT-001"
        )).thenReturn(false);

        when(patientRepository.save(any(Patient.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        PatientResponse response =
                patientService.createPatient(organizationId, request);

        assertEquals(organizationId, response.organizationId());
        assertEquals("PAT-001", response.patientCode());
        assertEquals("Rahul", response.firstName());

        verify(organizationService).verifyOrganizationAdmin(organizationId);
        verify(patientRepository).save(any(Patient.class));
        verify(auditService).record(
                eq(organizationId),
                eq("PATIENT_CREATED"),
                eq("PATIENT"),
                isNull(),
                isNull(),
                any(),
                isNull()
        );
    }

    @Test
    void shouldThrowExceptionWhenPatientCodeAlreadyExists() {

        Long organizationId = 1L;

        CreatePatientRequest request = new CreatePatientRequest(
                "PAT-001",
                "Rahul",
                "Sharma",
                null,
                null,
                null,
                null,
                null
        );

        when(patientRepository.existsByOrganizationIdAndPatientCode(
                organizationId, "PAT-001"
        )).thenReturn(true);

        assertThrows(
                DuplicatePatientCodeException.class,
                () -> patientService.createPatient(organizationId, request)
        );

        verify(patientRepository, never()).save(any(Patient.class));
        verifyNoInteractions(auditService);
    }

    @Test
    void shouldGetPatientSuccessfully() {

        Long organizationId = 1L;
        Long patientId = 10L;

        Patient patient = new Patient();
        patient.setOrganizationId(organizationId);
        patient.setPatientCode("PAT-001");
        patient.setFirstName("Rahul");

        when(patientRepository.findByIdAndOrganizationId(
                patientId, organizationId
        )).thenReturn(Optional.of(patient));

        PatientResponse response =
                patientService.getPatient(organizationId, patientId);

        assertEquals("PAT-001", response.patientCode());
        assertEquals("Rahul", response.firstName());

        verify(organizationService).verifyOrganizationAdmin(organizationId);
    }

    @Test
    void shouldThrowExceptionWhenPatientDoesNotExist() {

        Long organizationId = 1L;
        Long patientId = 10L;

        when(patientRepository.findByIdAndOrganizationId(
                patientId, organizationId
        )).thenReturn(Optional.empty());

        assertThrows(
                PatientNotFoundException.class,
                () -> patientService.getPatient(organizationId, patientId)
        );
    }

    @Test
    void shouldGetAllPatientsForOrganization() {

        Long organizationId = 1L;

        Patient firstPatient = new Patient();
        firstPatient.setOrganizationId(organizationId);
        firstPatient.setPatientCode("PAT-001");
        firstPatient.setFirstName("Rahul");

        Patient secondPatient = new Patient();
        secondPatient.setOrganizationId(organizationId);
        secondPatient.setPatientCode("PAT-002");
        secondPatient.setFirstName("Priya");

        when(patientRepository.findAllByOrganizationId(organizationId))
                .thenReturn(List.of(firstPatient, secondPatient));

        List<PatientResponse> responses =
                patientService.getPatients(organizationId);

        assertEquals(2, responses.size());
        assertEquals("PAT-001", responses.get(0).patientCode());
        assertEquals("PAT-002", responses.get(1).patientCode());

        verify(organizationService).verifyOrganizationAdmin(organizationId);
    }

    @Test
    void shouldUpdatePatientSuccessfully() {

        Long organizationId = 1L;
        Long patientId = 10L;

        Patient patient = new Patient();
        patient.setOrganizationId(organizationId);
        patient.setPatientCode("PAT-001");
        patient.setFirstName("Rahul");
        patient.setLastName("Sharma");

        UpdatePatientRequest request = new UpdatePatientRequest(
                "Rahul",
                "Sharma Updated",
                LocalDate.of(1995, 5, 10),
                "MALE",
                "9876543211",
                "rahul.updated@example.com",
                "Pune"
        );

        when(patientRepository.findByIdAndOrganizationId(
                patientId, organizationId
        )).thenReturn(Optional.of(patient));

        when(patientRepository.save(any(Patient.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        PatientResponse response =
                patientService.updatePatient(organizationId, patientId, request);

        assertEquals("Rahul", response.firstName());
        assertEquals("Sharma Updated", response.lastName());
        assertEquals("rahul.updated@example.com", response.email());
        assertEquals("Pune", response.address());

        verify(organizationService).verifyOrganizationAdmin(organizationId);
        verify(patientRepository).save(patient);
        verifyNoInteractions(auditService);
    }

    @Test
    void shouldThrowExceptionWhenUpdatingNonExistingPatient() {

        Long organizationId = 1L;
        Long patientId = 10L;

        UpdatePatientRequest request = new UpdatePatientRequest(
                "Rahul",
                "Sharma",
                null,
                null,
                null,
                null,
                null
        );

        when(patientRepository.findByIdAndOrganizationId(
                patientId, organizationId
        )).thenReturn(Optional.empty());

        assertThrows(
                PatientNotFoundException.class,
                () -> patientService.updatePatient(
                        organizationId, patientId, request
                )
        );

        verify(patientRepository, never()).save(any(Patient.class));
    }

    @Test
    void shouldDeactivatePatientSuccessfully() {

        Long organizationId = 1L;
        Long patientId = 10L;

        Patient patient = new Patient();
        patient.setOrganizationId(organizationId);
        patient.setPatientCode("PAT-001");
        patient.setFirstName("Rahul");
        patient.setStatus("ACTIVE");

        ChangePatientStatusRequest request =
                new ChangePatientStatusRequest("INACTIVE");

        when(patientRepository.findByIdAndOrganizationId(
                patientId, organizationId
        )).thenReturn(Optional.of(patient));

        when(patientRepository.save(any(Patient.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        PatientResponse response =
                patientService.updatePatientStatus(
                        organizationId, patientId, request
                );

        assertEquals("INACTIVE", response.status());

        verify(organizationService).verifyOrganizationAdmin(organizationId);
        verify(patientRepository).save(patient);
        verify(auditService).record(
                eq(organizationId),
                eq("PATIENT_DEACTIVATED"),
                eq("PATIENT"),
                any(),
                any(),
                any(),
                isNull()
        );
    }

    @Test
    void shouldReactivatePatientSuccessfully() {

        Long organizationId = 1L;
        Long patientId = 10L;

        Patient patient = new Patient();
        patient.setOrganizationId(organizationId);
        patient.setPatientCode("PAT-001");
        patient.setFirstName("Rahul");
        patient.setStatus("INACTIVE");

        ChangePatientStatusRequest request =
                new ChangePatientStatusRequest("ACTIVE");

        when(patientRepository.findByIdAndOrganizationId(
                patientId, organizationId
        )).thenReturn(Optional.of(patient));

        when(patientRepository.save(any(Patient.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        PatientResponse response =
                patientService.updatePatientStatus(
                        organizationId, patientId, request
                );

        assertEquals("ACTIVE", response.status());

        verify(organizationService).verifyOrganizationAdmin(organizationId);
        verify(patientRepository).save(patient);
        verify(auditService).record(
                eq(organizationId),
                eq("PATIENT_ACTIVATED"),
                eq("PATIENT"),
                any(),
                any(),
                any(),
                isNull()
        );
    }
}
