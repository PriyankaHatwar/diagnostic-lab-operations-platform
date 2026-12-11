
package com.diagnosticlab.sample.service;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;

import com.diagnosticlab.audit.service.AuditService;
import com.diagnosticlab.catalog.domain.DiagnosticTest;
import com.diagnosticlab.catalog.repository.DiagnosticTestRepository;
import com.diagnosticlab.common.exception.DiagnosticTestNotFoundException;
import com.diagnosticlab.common.exception.DuplicateSampleCodeException;
import com.diagnosticlab.common.exception.SampleNotFoundException;
import com.diagnosticlab.iam.service.OrganizationService;
import com.diagnosticlab.order.domain.OrderTest;
import com.diagnosticlab.order.domain.TestOrder;
import com.diagnosticlab.order.repository.OrderTestRepository;
import com.diagnosticlab.order.repository.TestOrderRepository;
import com.diagnosticlab.sample.domain.Sample;
import com.diagnosticlab.sample.domain.SampleOrderTest;
import com.diagnosticlab.sample.dto.CreateSampleRequest;
import com.diagnosticlab.sample.dto.SampleResponse;
import com.diagnosticlab.sample.dto.UpdateSampleStatusRequest;
import com.diagnosticlab.sample.repository.SampleOrderTestRepository;
import com.diagnosticlab.sample.repository.SampleRepository;

@Service
public class SampleService {

    private final SampleRepository sampleRepository;
    private final SampleOrderTestRepository sampleOrderTestRepository;
    private final TestOrderRepository testOrderRepository;
    private final OrderTestRepository orderTestRepository;
    private final DiagnosticTestRepository diagnosticTestRepository;
    private final OrganizationService organizationService;
    private final AuditService auditService;

    public SampleService(
            SampleRepository sampleRepository,
            SampleOrderTestRepository sampleOrderTestRepository,
            TestOrderRepository testOrderRepository,
            OrderTestRepository orderTestRepository,
            DiagnosticTestRepository diagnosticTestRepository,
            OrganizationService organizationService,
            AuditService auditService) {

        this.sampleRepository = sampleRepository;
        this.sampleOrderTestRepository = sampleOrderTestRepository;
        this.testOrderRepository = testOrderRepository;
        this.orderTestRepository = orderTestRepository;
        this.diagnosticTestRepository = diagnosticTestRepository;
        this.organizationService = organizationService;
        this.auditService = auditService;
    }

    @Transactional
    public SampleResponse createSample(
            Long organizationId,
            CreateSampleRequest request) {

        organizationService.verifyOrganizationAdmin(organizationId);

        if (sampleRepository.existsByOrganizationIdAndSampleCode(
                organizationId, request.getSampleCode())) {
            throw new DuplicateSampleCodeException(
                    "Sample code already exists in this organization");
        }

        TestOrder order = testOrderRepository
                .findByIdAndOrganizationId(
                        request.getOrderId(), organizationId)
                .orElseThrow(() ->
                        new IllegalStateException("Test order not found"));

        Set<Long> requestedOrderTestIds = new HashSet<>(
                request.getOrderTestIds());

        if (requestedOrderTestIds.size()
                != request.getOrderTestIds().size()) {
            throw new IllegalStateException(
                    "Duplicate order test IDs are not allowed");
        }

        List<OrderTest> orderTests = new ArrayList<>();

        for (Long orderTestId : request.getOrderTestIds()) {

            OrderTest orderTest = orderTestRepository
                    .findByIdAndOrderIdAndOrganizationId(
                            orderTestId,
                            order.getId(),
                            organizationId)
                    .orElseThrow(() ->
                            new IllegalStateException(
                                    "Order test not found: " + orderTestId));

            if ("CANCELLED".equals(orderTest.getStatus())) {
                throw new IllegalStateException(
                        "Cancelled order tests cannot be linked to a sample");
            }

            DiagnosticTest diagnosticTest = diagnosticTestRepository
                    .findByIdAndOrganizationId(
                            orderTest.getTestId(), organizationId)
                    .orElseThrow(() ->
                            new DiagnosticTestNotFoundException(
                                    "Diagnostic test not found: "
                                            + orderTest.getTestId()));

            if (!request.getSampleType().equalsIgnoreCase(
                    diagnosticTest.getSampleType())) {
                throw new IllegalStateException(
                        "Sample type does not match diagnostic test: "
                                + diagnosticTest.getTestName());
            }

            orderTests.add(orderTest);
        }

        Sample sample = new Sample();

        sample.setOrganizationId(organizationId);
        sample.setOrderId(order.getId());
        sample.setSampleCode(request.getSampleCode());
        sample.setSampleType(request.getSampleType());
        sample.setCollectedAt(request.getCollectedAt());
        sample.setStatus("COLLECTED");

        Sample savedSample = sampleRepository.save(sample);

        for (OrderTest orderTest : orderTests) {

            SampleOrderTest association = new SampleOrderTest();

            association.setOrganizationId(organizationId);
            association.setOrderId(order.getId());
            association.setSampleId(savedSample.getId());
            association.setOrderTestId(orderTest.getId());

            sampleOrderTestRepository.save(association);
        }

        return mapToResponse(savedSample);
    }

    @Transactional(readOnly = true)
    public SampleResponse getSample(
            Long organizationId,
            Long sampleId) {

        organizationService.verifyOrganizationAdmin(organizationId);

        Sample sample = sampleRepository
                .findByIdAndOrganizationId(sampleId, organizationId)
                .orElseThrow(() ->
                        new SampleNotFoundException("Sample not found"));

        return mapToResponse(sample);
    }

    @Transactional(readOnly = true)
    public List<SampleResponse> getSamplesByOrder(
            Long organizationId,
            Long orderId) {

        organizationService.verifyOrganizationAdmin(organizationId);

        testOrderRepository
                .findByIdAndOrganizationId(orderId, organizationId)
                .orElseThrow(() ->
                        new IllegalStateException("Test order not found"));

        return sampleRepository
                .findAllByOrderIdAndOrganizationId(
                        orderId, organizationId)
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Transactional
    public SampleResponse updateSampleStatus(
            Long organizationId,
            Long sampleId,
            UpdateSampleStatusRequest request) {

        organizationService.verifyOrganizationAdmin(organizationId);

        Sample sample = sampleRepository
                .findByIdAndOrganizationId(sampleId, organizationId)
                .orElseThrow(() ->
                        new SampleNotFoundException("Sample not found"));

        String currentStatus = sample.getStatus();
        String newStatus = request.getStatus().trim().toUpperCase();

        if (!isValidTransition(currentStatus, newStatus)) {
            throw new IllegalStateException(
                    "Invalid sample status transition from "
                            + currentStatus + " to " + newStatus);
        }

        if ("REJECTED".equals(newStatus)) {

            if (request.getRejectionReason() == null
                    || request.getRejectionReason().isBlank()) {
                throw new IllegalStateException(
                        "Rejection reason is required");
            }

            sample.setRejectionReason(
                    request.getRejectionReason().trim());
        }

        if ("ACCESSIONED".equals(newStatus)) {
            sample.setAccessionedAt(
                    java.time.LocalDateTime.now());
        }

        sample.setStatus(newStatus);

        Sample updatedSample = sampleRepository.save(sample);

        recordSampleStatusAudit(
                organizationId,
                updatedSample,
                currentStatus,
                newStatus);

        return mapToResponse(updatedSample);
    }

    private void recordSampleStatusAudit(
            Long organizationId,
            Sample sample,
            String oldStatus,
            String newStatus) {

        String action = switch (newStatus) {
            case "IN_PROCESS" -> "SAMPLE_PROCESSING_STARTED";
            case "REJECTED" -> "SAMPLE_REJECTED";
            case "CANCELLED" -> "SAMPLE_CANCELLED";
            default -> null;
        };

        if (action == null) {
            return;
        }

        ObjectNode oldValues =
                JsonNodeFactory.instance.objectNode();
        oldValues.put("status", oldStatus);

        ObjectNode newValues =
                JsonNodeFactory.instance.objectNode();
        newValues.put("status", newStatus);

        auditService.record(
                organizationId,
                action,
                "SAMPLE",
                sample.getId(),
                oldValues,
                newValues,
                null);
    }

    private boolean isValidTransition(
            String currentStatus,
            String newStatus) {

        return switch (currentStatus) {

            case "COLLECTED" ->
                    "ACCESSIONED".equals(newStatus)
                    || "REJECTED".equals(newStatus)
                    || "CANCELLED".equals(newStatus);

            case "ACCESSIONED" ->
                    "IN_PROCESS".equals(newStatus)
                    || "REJECTED".equals(newStatus)
                    || "CANCELLED".equals(newStatus);

            case "IN_PROCESS" ->
                    "REJECTED".equals(newStatus)
                    || "CANCELLED".equals(newStatus);

            default -> false;
        };
    }

    private SampleResponse mapToResponse(Sample sample) {

        List<Long> orderTestIds = sampleOrderTestRepository
                .findAllBySampleIdAndOrganizationId(
                        sample.getId(),
                        sample.getOrganizationId())
                .stream()
                .map(SampleOrderTest::getOrderTestId)
                .toList();

        SampleResponse response = new SampleResponse();

        response.setId(sample.getId());
        response.setOrganizationId(sample.getOrganizationId());
        response.setOrderId(sample.getOrderId());
        response.setSampleCode(sample.getSampleCode());
        response.setSampleType(sample.getSampleType());
        response.setStatus(sample.getStatus());
        response.setCollectedAt(sample.getCollectedAt());
        response.setAccessionedAt(sample.getAccessionedAt());
        response.setRejectionReason(sample.getRejectionReason());
        response.setCreatedAt(sample.getCreatedAt());
        response.setUpdatedAt(sample.getUpdatedAt());
        response.setOrderTestIds(orderTestIds);

        return response;
    }
}
