
package com.diagnosticlab.catalog.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import com.diagnosticlab.catalog.dto.ChangeDiagnosticTestStatusRequest;
import com.diagnosticlab.catalog.dto.CreateDiagnosticTestRequest;
import com.diagnosticlab.catalog.dto.DiagnosticTestResponse;
import com.diagnosticlab.catalog.dto.UpdateDiagnosticTestRequest;
import com.diagnosticlab.catalog.service.DiagnosticTestService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/organizations/{organizationId}/tests")
public class DiagnosticTestController {

    private final DiagnosticTestService diagnosticTestService;

    public DiagnosticTestController(
        DiagnosticTestService diagnosticTestService
    ) {
        this.diagnosticTestService = diagnosticTestService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public DiagnosticTestResponse createDiagnosticTest(
        @PathVariable Long organizationId,
        @Valid @RequestBody CreateDiagnosticTestRequest request
    ) {
        return diagnosticTestService.createDiagnosticTest(
            organizationId,
            request
        );
    }

    @GetMapping("/{testId}")
    public DiagnosticTestResponse getDiagnosticTest(
        @PathVariable Long organizationId,
        @PathVariable Long testId
    ) {
        return diagnosticTestService.getDiagnosticTest(
            organizationId,
            testId
        );
    }

    @GetMapping
    public List<DiagnosticTestResponse> getDiagnosticTests(
        @PathVariable Long organizationId
    ) {
        return diagnosticTestService.getDiagnosticTests(organizationId);
    }

    @PutMapping("/{testId}")
    public DiagnosticTestResponse updateDiagnosticTest(
        @PathVariable Long organizationId,
        @PathVariable Long testId,
        @Valid @RequestBody UpdateDiagnosticTestRequest request
    ) {
        return diagnosticTestService.updateDiagnosticTest(
            organizationId,
            testId,
            request
        );
    }

    @PatchMapping("/{testId}/status")
    public DiagnosticTestResponse updateDiagnosticTestStatus(
        @PathVariable Long organizationId,
        @PathVariable Long testId,
        @Valid @RequestBody ChangeDiagnosticTestStatusRequest request
    ) {
        return diagnosticTestService.updateDiagnosticTestStatus(
            organizationId,
            testId,
            request
        );
    }
}
