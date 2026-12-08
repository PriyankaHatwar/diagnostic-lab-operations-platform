
package com.diagnosticlab.catalog.service;

import com.diagnosticlab.catalog.domain.DiagnosticTest;
import com.diagnosticlab.catalog.dto.ChangeDiagnosticTestStatusRequest;
import com.diagnosticlab.catalog.dto.CreateDiagnosticTestRequest;
import com.diagnosticlab.catalog.dto.DiagnosticTestResponse;
import com.diagnosticlab.catalog.dto.UpdateDiagnosticTestRequest;
import com.diagnosticlab.catalog.repository.DiagnosticTestRepository;
import com.diagnosticlab.common.exception.DiagnosticTestNotFoundException;
import com.diagnosticlab.common.exception.DuplicateDiagnosticTestCodeException;
import com.diagnosticlab.iam.service.OrganizationService;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DiagnosticTestServiceTest {

    @Mock
    private DiagnosticTestRepository diagnosticTestRepository;

    @Mock
    private OrganizationService organizationService;

    @InjectMocks
    private DiagnosticTestService diagnosticTestService;

    @Test
    void shouldCreateDiagnosticTestSuccessfully() {

        Long organizationId = 1L;

        CreateDiagnosticTestRequest request =
                new CreateDiagnosticTestRequest(
                        "CBC",
                        "Complete Blood Count",
                        "Measures blood components",
                        new BigDecimal("500.00"),
                        "BLOOD",
                        24
                );

        when(diagnosticTestRepository.existsByOrganizationIdAndTestCode(
                organizationId, "CBC"
        )).thenReturn(false);

        when(diagnosticTestRepository.save(any(DiagnosticTest.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        DiagnosticTestResponse response =
                diagnosticTestService.createDiagnosticTest(
                        organizationId, request
                );

        assertEquals(organizationId, response.organizationId());
        assertEquals("CBC", response.testCode());
        assertEquals("Complete Blood Count", response.testName());
        assertEquals(new BigDecimal("500.00"), response.price());
        assertEquals("ACTIVE", response.status());

        verify(organizationService).verifyOrganizationAdmin(organizationId);
        verify(diagnosticTestRepository).save(any(DiagnosticTest.class));
    }

    @Test
    void shouldThrowExceptionWhenTestCodeAlreadyExists() {

        Long organizationId = 1L;

        CreateDiagnosticTestRequest request =
                new CreateDiagnosticTestRequest(
                        "CBC",
                        "Complete Blood Count",
                        "Measures blood components",
                        new BigDecimal("500.00"),
                        "BLOOD",
                        24
                );

        when(diagnosticTestRepository.existsByOrganizationIdAndTestCode(
                organizationId, "CBC"
        )).thenReturn(true);

        assertThrows(
                DuplicateDiagnosticTestCodeException.class,
                () -> diagnosticTestService.createDiagnosticTest(
                        organizationId, request
                )
        );

        verify(diagnosticTestRepository, never())
                .save(any(DiagnosticTest.class));
    }

    @Test
    void shouldGetDiagnosticTestSuccessfully() {

        Long organizationId = 1L;
        Long testId = 10L;

        DiagnosticTest diagnosticTest = createDiagnosticTest(
                organizationId, "CBC", "Complete Blood Count"
        );

        when(diagnosticTestRepository.findByIdAndOrganizationId(
                testId, organizationId
        )).thenReturn(Optional.of(diagnosticTest));

        DiagnosticTestResponse response =
                diagnosticTestService.getDiagnosticTest(
                        organizationId, testId
                );

        assertEquals("CBC", response.testCode());
        assertEquals("Complete Blood Count", response.testName());

        verify(organizationService).verifyOrganizationAdmin(organizationId);
    }

    @Test
    void shouldThrowExceptionWhenDiagnosticTestDoesNotExist() {

        Long organizationId = 1L;
        Long testId = 10L;

        when(diagnosticTestRepository.findByIdAndOrganizationId(
                testId, organizationId
        )).thenReturn(Optional.empty());

        assertThrows(
                DiagnosticTestNotFoundException.class,
                () -> diagnosticTestService.getDiagnosticTest(
                        organizationId, testId
                )
        );
    }

    @Test
    void shouldGetAllDiagnosticTestsForOrganization() {

        Long organizationId = 1L;

        DiagnosticTest firstTest = createDiagnosticTest(
                organizationId, "CBC", "Complete Blood Count"
        );

        DiagnosticTest secondTest = createDiagnosticTest(
                organizationId, "LFT", "Liver Function Test"
        );

        when(diagnosticTestRepository.findAllByOrganizationId(organizationId))
                .thenReturn(List.of(firstTest, secondTest));

        List<DiagnosticTestResponse> responses =
                diagnosticTestService.getDiagnosticTests(organizationId);

        assertEquals(2, responses.size());
        assertEquals("CBC", responses.get(0).testCode());
        assertEquals("LFT", responses.get(1).testCode());

        verify(organizationService).verifyOrganizationAdmin(organizationId);
    }

    @Test
    void shouldUpdateDiagnosticTestSuccessfully() {

        Long organizationId = 1L;
        Long testId = 10L;

        DiagnosticTest diagnosticTest = createDiagnosticTest(
                organizationId, "CBC", "Complete Blood Count"
        );

        UpdateDiagnosticTestRequest request =
                new UpdateDiagnosticTestRequest(
                        "Complete Blood Count Updated",
                        "Updated description",
                        new BigDecimal("600.00"),
                        "BLOOD",
                        36
                );

        when(diagnosticTestRepository.findByIdAndOrganizationId(
                testId, organizationId
        )).thenReturn(Optional.of(diagnosticTest));

        when(diagnosticTestRepository.save(any(DiagnosticTest.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        DiagnosticTestResponse response =
                diagnosticTestService.updateDiagnosticTest(
                        organizationId, testId, request
                );

        assertEquals("CBC", response.testCode());
        assertEquals("Complete Blood Count Updated", response.testName());
        assertEquals(new BigDecimal("600.00"), response.price());
        assertEquals(36, response.turnaroundTimeHours());

        verify(organizationService).verifyOrganizationAdmin(organizationId);
        verify(diagnosticTestRepository).save(diagnosticTest);
    }

    @Test
    void shouldChangeDiagnosticTestStatusSuccessfully() {

        Long organizationId = 1L;
        Long testId = 10L;

        DiagnosticTest diagnosticTest = createDiagnosticTest(
                organizationId, "CBC", "Complete Blood Count"
        );

        ChangeDiagnosticTestStatusRequest request =
                new ChangeDiagnosticTestStatusRequest("INACTIVE");

        when(diagnosticTestRepository.findByIdAndOrganizationId(
                testId, organizationId
        )).thenReturn(Optional.of(diagnosticTest));

        when(diagnosticTestRepository.save(any(DiagnosticTest.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        DiagnosticTestResponse response =
                diagnosticTestService.updateDiagnosticTestStatus(
                        organizationId, testId, request
                );

        assertEquals("INACTIVE", response.status());

        verify(organizationService).verifyOrganizationAdmin(organizationId);
        verify(diagnosticTestRepository).save(diagnosticTest);
    }

    private DiagnosticTest createDiagnosticTest(
            Long organizationId,
            String testCode,
            String testName
    ) {

        DiagnosticTest diagnosticTest = new DiagnosticTest();
        diagnosticTest.setOrganizationId(organizationId);
        diagnosticTest.setTestCode(testCode);
        diagnosticTest.setTestName(testName);
        diagnosticTest.setDescription("Diagnostic test description");
        diagnosticTest.setPrice(new BigDecimal("500.00"));
        diagnosticTest.setSampleType("BLOOD");
        diagnosticTest.setTurnaroundTimeHours(24);
        diagnosticTest.setStatus("ACTIVE");

        return diagnosticTest;
    }
}
