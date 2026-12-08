
package com.diagnosticlab.catalog.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.diagnosticlab.catalog.domain.DiagnosticTest;
import com.diagnosticlab.catalog.dto.ChangeDiagnosticTestStatusRequest;
import com.diagnosticlab.catalog.dto.CreateDiagnosticTestRequest;
import com.diagnosticlab.catalog.dto.DiagnosticTestResponse;
import com.diagnosticlab.catalog.dto.UpdateDiagnosticTestRequest;
import com.diagnosticlab.catalog.repository.DiagnosticTestRepository;
import com.diagnosticlab.common.exception.DiagnosticTestNotFoundException;
import com.diagnosticlab.common.exception.DuplicateDiagnosticTestCodeException;
import com.diagnosticlab.iam.service.OrganizationService;

@Service
public class DiagnosticTestService {

    private final DiagnosticTestRepository diagnosticTestRepository;
    private final OrganizationService organizationService;

    public DiagnosticTestService(
        DiagnosticTestRepository diagnosticTestRepository,
        OrganizationService organizationService
    ) {
        this.diagnosticTestRepository = diagnosticTestRepository;
        this.organizationService = organizationService;
    }

    @Transactional
    public DiagnosticTestResponse createDiagnosticTest(
        Long organizationId,
        CreateDiagnosticTestRequest request
    ) {
        organizationService.verifyOrganizationAdmin(organizationId);

        if (diagnosticTestRepository.existsByOrganizationIdAndTestCode(
            organizationId,
            request.testCode()
        )) {
            throw new DuplicateDiagnosticTestCodeException(
                "Diagnostic test code already exists in this organization"
            );
        }

        DiagnosticTest diagnosticTest = new DiagnosticTest();

        diagnosticTest.setOrganizationId(organizationId);
        diagnosticTest.setTestCode(request.testCode());
        diagnosticTest.setTestName(request.testName());
        diagnosticTest.setDescription(request.description());
        diagnosticTest.setPrice(request.price());
        diagnosticTest.setSampleType(request.sampleType());
        diagnosticTest.setTurnaroundTimeHours(request.turnaroundTimeHours());

        DiagnosticTest savedTest =
            diagnosticTestRepository.save(diagnosticTest);

        return mapToResponse(savedTest);
    }

    @Transactional(readOnly = true)
    public DiagnosticTestResponse getDiagnosticTest(
        Long organizationId,
        Long testId
    ) {
        organizationService.verifyOrganizationAdmin(organizationId);

        DiagnosticTest diagnosticTest = findDiagnosticTest(
            organizationId,
            testId
        );

        return mapToResponse(diagnosticTest);
    }

    @Transactional(readOnly = true)
    public List<DiagnosticTestResponse> getDiagnosticTests(
        Long organizationId
    ) {
        organizationService.verifyOrganizationAdmin(organizationId);

        return diagnosticTestRepository
            .findAllByOrganizationId(organizationId)
            .stream()
            .map(this::mapToResponse)
            .toList();
    }

    @Transactional
    public DiagnosticTestResponse updateDiagnosticTest(
        Long organizationId,
        Long testId,
        UpdateDiagnosticTestRequest request
    ) {
        organizationService.verifyOrganizationAdmin(organizationId);

        DiagnosticTest diagnosticTest = findDiagnosticTest(
            organizationId,
            testId
        );

        diagnosticTest.setTestName(request.testName());
        diagnosticTest.setDescription(request.description());
        diagnosticTest.setPrice(request.price());
        diagnosticTest.setSampleType(request.sampleType());
        diagnosticTest.setTurnaroundTimeHours(
            request.turnaroundTimeHours()
        );

        DiagnosticTest updatedTest =
            diagnosticTestRepository.save(diagnosticTest);

        return mapToResponse(updatedTest);
    }

    @Transactional
    public DiagnosticTestResponse updateDiagnosticTestStatus(
        Long organizationId,
        Long testId,
        ChangeDiagnosticTestStatusRequest request
    ) {
        organizationService.verifyOrganizationAdmin(organizationId);

        DiagnosticTest diagnosticTest = findDiagnosticTest(
            organizationId,
            testId
        );

        diagnosticTest.setStatus(request.status());

        DiagnosticTest updatedTest =
            diagnosticTestRepository.save(diagnosticTest);

        return mapToResponse(updatedTest);
    }

    private DiagnosticTest findDiagnosticTest(
        Long organizationId,
        Long testId
    ) {
        return diagnosticTestRepository
            .findByIdAndOrganizationId(testId, organizationId)
            .orElseThrow(() -> new DiagnosticTestNotFoundException(
                "Diagnostic test not found"
            ));
    }

    private DiagnosticTestResponse mapToResponse(
        DiagnosticTest diagnosticTest
    ) {
        return new DiagnosticTestResponse(
            diagnosticTest.getId(),
            diagnosticTest.getOrganizationId(),
            diagnosticTest.getTestCode(),
            diagnosticTest.getTestName(),
            diagnosticTest.getDescription(),
            diagnosticTest.getPrice(),
            diagnosticTest.getSampleType(),
            diagnosticTest.getTurnaroundTimeHours(),
            diagnosticTest.getStatus(),
            diagnosticTest.getCreatedAt(),
            diagnosticTest.getUpdatedAt()
        );
    }
}
