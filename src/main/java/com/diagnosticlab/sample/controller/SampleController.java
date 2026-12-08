
package com.diagnosticlab.sample.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.diagnosticlab.sample.dto.CreateSampleRequest;
import com.diagnosticlab.sample.dto.SampleResponse;
import com.diagnosticlab.sample.dto.UpdateSampleStatusRequest;
import com.diagnosticlab.sample.service.SampleService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/organizations/{organizationId}")
public class SampleController {

    private final SampleService sampleService;

    public SampleController(SampleService sampleService) {
        this.sampleService = sampleService;
    }

    @PostMapping("/samples")
    public ResponseEntity<SampleResponse> createSample(
            @PathVariable Long organizationId,
            @Valid @RequestBody CreateSampleRequest request) {

        SampleResponse response =
                sampleService.createSample(organizationId, request);

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/samples/{sampleId}")
    public ResponseEntity<SampleResponse> getSample(
            @PathVariable Long organizationId,
            @PathVariable Long sampleId) {

        return ResponseEntity.ok(
                sampleService.getSample(organizationId, sampleId));
    }

    @GetMapping("/orders/{orderId}/samples")
    public ResponseEntity<List<SampleResponse>> getSamplesByOrder(
            @PathVariable Long organizationId,
            @PathVariable Long orderId) {

        return ResponseEntity.ok(
                sampleService.getSamplesByOrder(organizationId, orderId));
    }

    @PatchMapping("/samples/{sampleId}/status")
    public ResponseEntity<SampleResponse> updateSampleStatus(
            @PathVariable Long organizationId,
            @PathVariable Long sampleId,
            @Valid @RequestBody UpdateSampleStatusRequest request) {

        return ResponseEntity.ok(
                sampleService.updateSampleStatus(
                        organizationId, sampleId, request));
    }
}
