
package com.diagnosticlab.result.service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.diagnosticlab.audit.service.AuditService;
import com.diagnosticlab.common.exception.OrganizationAccessDeniedException;
import com.diagnosticlab.iam.service.OrganizationService;
import com.diagnosticlab.order.domain.OrderTest;
import com.diagnosticlab.order.repository.OrderTestRepository;
import com.diagnosticlab.order.repository.TestOrderRepository;
import com.diagnosticlab.result.domain.ResultDetail;
import com.diagnosticlab.result.domain.ResultHistory;
import com.diagnosticlab.result.domain.TestResult;
import com.diagnosticlab.result.dto.CreateResultRequest;
import com.diagnosticlab.result.dto.CorrectResultRequest;
import com.diagnosticlab.result.dto.ResultHistoryResponse;
import com.diagnosticlab.result.dto.ResultParameterRequest;
import com.diagnosticlab.result.dto.ResultResponse;
import com.diagnosticlab.result.dto.VerifyResultRequest;
import com.diagnosticlab.result.repository.ResultDetailRepository;
import com.diagnosticlab.result.repository.ResultHistoryRepository;
import com.diagnosticlab.result.repository.TestResultRepository;
import com.diagnosticlab.sample.domain.Sample;
import com.diagnosticlab.sample.repository.SampleOrderTestRepository;
import com.diagnosticlab.sample.repository.SampleRepository;

@Service
public class ResultService {

    private final TestResultRepository testResultRepository;
    private final ResultDetailRepository resultDetailRepository;
    private final ResultHistoryRepository resultHistoryRepository;
    private final SampleRepository sampleRepository;
    private final SampleOrderTestRepository sampleOrderTestRepository;
    private final TestOrderRepository testOrderRepository;
    private final OrderTestRepository orderTestRepository;
    private final OrganizationService organizationService;
    private final ObjectMapper objectMapper;
    private final AuditService auditService;

    public ResultService(
            TestResultRepository testResultRepository,
            ResultDetailRepository resultDetailRepository,
            ResultHistoryRepository resultHistoryRepository,
            SampleRepository sampleRepository,
            SampleOrderTestRepository sampleOrderTestRepository,
            TestOrderRepository testOrderRepository,
            OrderTestRepository orderTestRepository,
            OrganizationService organizationService,
            ObjectMapper objectMapper,
            AuditService auditService) {

        this.testResultRepository = testResultRepository;
        this.resultDetailRepository = resultDetailRepository;
        this.resultHistoryRepository = resultHistoryRepository;
        this.sampleRepository = sampleRepository;
        this.sampleOrderTestRepository = sampleOrderTestRepository;
        this.testOrderRepository = testOrderRepository;
        this.orderTestRepository = orderTestRepository;
        this.organizationService = organizationService;
        this.objectMapper = objectMapper;
        this.auditService = auditService;
    }

    @Transactional
    public ResultResponse createResult(
            Long organizationId,
            Long orderId,
            Long orderTestId,
            CreateResultRequest request) {

        organizationService.verifyOrganizationAdmin(organizationId);

        testOrderRepository.findByIdAndOrganizationId(
                orderId, organizationId
        ).orElseThrow(() ->
                new IllegalStateException("Test order was not found."));

        OrderTest orderTest = orderTestRepository
                .findByIdAndOrderIdAndOrganizationId(
                        orderTestId, orderId, organizationId
                )
                .orElseThrow(() ->
                        new IllegalStateException("Order test was not found."));

        if ("CANCELLED".equals(orderTest.getStatus())) {
            throw new IllegalStateException(
                    "Results cannot be entered for a cancelled order test.");
        }

        Sample sample = sampleRepository
                .findByIdAndOrganizationId(
                        request.getSampleId(), organizationId
                )
                .orElseThrow(() ->
                        new IllegalStateException("Sample was not found."));

        if (!sample.getOrderId().equals(orderId)) {
            throw new IllegalStateException(
                    "Sample does not belong to this test order.");
        }

        if (!"IN_PROCESS".equals(sample.getStatus())) {
            throw new IllegalStateException(
                    "Results can only be entered for samples in IN_PROCESS status.");
        }

        boolean sampleLinkedToOrderTest =
                sampleOrderTestRepository
                        .existsByOrganizationIdAndSampleIdAndOrderTestId(
                                organizationId,
                                sample.getId(),
                                orderTestId
                        );

        if (!sampleLinkedToOrderTest) {
            throw new IllegalStateException(
                    "Sample is not linked to this order test.");
        }

        boolean resultAlreadyExists =
                testResultRepository
                        .existsByOrganizationIdAndOrderTestId(
                                organizationId, orderTestId
                        );

        if (resultAlreadyExists) {
            throw new IllegalStateException(
                    "A result already exists for this order test.");
        }

        validateDuplicateParameterCodes(request.getParameters());

        Long authenticatedUserId = getAuthenticatedUserId();

        TestResult testResult = new TestResult();
        testResult.setOrganizationId(organizationId);
        testResult.setOrderTestId(orderTestId);
        testResult.setResultStatus("ENTERED");
        testResult.setEnteredBy(authenticatedUserId);

        TestResult savedResult =
                testResultRepository.save(testResult);

        List<ResultDetail> details = new ArrayList<>();

        for (ResultParameterRequest parameter : request.getParameters()) {
            ResultDetail detail = new ResultDetail();
            detail.setOrganizationId(organizationId);
            detail.setTestResultId(savedResult.getId());
            detail.setParameterCode(
                    parameter.getParameterCode().trim().toUpperCase()
            );
            detail.setParameterName(parameter.getParameterName().trim());
            detail.setResultValue(parameter.getResultValue().trim());
            detail.setUnit(parameter.getUnit());
            detail.setReferenceRange(parameter.getReferenceRange());
            detail.setFlag(parameter.getFlag());
            details.add(detail);
        }

        List<ResultDetail> savedDetails =
                resultDetailRepository.saveAll(details);

        ObjectNode newValues = objectMapper.createObjectNode();
        newValues.put("status", "ENTERED");

        auditService.record(
                organizationId,
                "RESULT_ENTERED",
                "RESULT",
                savedResult.getId(),
                null,
                newValues,
                null
        );

        return mapToResponse(savedResult, savedDetails);
    }

    @Transactional
    public ResultResponse verifyResult(
            Long organizationId,
            Long resultId,
            VerifyResultRequest request) {

        organizationService.verifyOrganizationAdmin(organizationId);

        TestResult testResult = testResultRepository
                .findByIdAndOrganizationId(resultId, organizationId)
                .orElseThrow(() ->
                        new IllegalStateException("Result was not found."));

        String currentStatus = testResult.getResultStatus();

        if (!"ENTERED".equals(currentStatus)
                && !"CORRECTED".equals(currentStatus)) {
            throw new IllegalStateException(
                    "Only ENTERED or CORRECTED results can be verified.");
        }

        List<ResultDetail> details =
                resultDetailRepository
                        .findAllByTestResultIdAndOrganizationId(
                                resultId, organizationId
                        );

        Long authenticatedUserId = getAuthenticatedUserId();

        String oldPayload = createResultPayload(testResult, details);

        testResult.setResultStatus("VERIFIED");
        testResult.setVerifiedBy(authenticatedUserId);
        testResult.setVerifiedAt(LocalDateTime.now());

        TestResult verifiedResult =
                testResultRepository.save(testResult);

        String newPayload = createResultPayload(
                verifiedResult, details
        );

        saveHistory(
                organizationId,
                resultId,
                oldPayload,
                newPayload,
                request.getReason().trim(),
                authenticatedUserId
        );

        ObjectNode oldValues = objectMapper.createObjectNode();
        oldValues.put("status", currentStatus);

        ObjectNode newValues = objectMapper.createObjectNode();
        newValues.put("status", "VERIFIED");

        auditService.record(
                organizationId,
                "RESULT_VERIFIED",
                "RESULT",
                resultId,
                oldValues,
                newValues,
                null
        );

        return mapToResponse(verifiedResult, details);
    }

    @Transactional
    public ResultResponse correctResult(
            Long organizationId,
            Long resultId,
            CorrectResultRequest request) {

        organizationService.verifyOrganizationAdmin(organizationId);

        TestResult testResult = testResultRepository
                .findByIdAndOrganizationId(resultId, organizationId)
                .orElseThrow(() ->
                        new IllegalStateException("Result was not found."));

        if (!"VERIFIED".equals(testResult.getResultStatus())) {
            throw new IllegalStateException(
                    "Only VERIFIED results can be corrected.");
        }

        validateDuplicateParameterCodes(request.getParameters());

        List<ResultDetail> oldDetails =
                resultDetailRepository
                        .findAllByTestResultIdAndOrganizationId(
                                resultId, organizationId
                        );

        Long authenticatedUserId = getAuthenticatedUserId();

        String oldPayload = createResultPayload(
                testResult, oldDetails
        );

        resultDetailRepository.deleteAll(oldDetails);
        resultDetailRepository.flush();

        List<ResultDetail> correctedDetails = new ArrayList<>();

        for (ResultParameterRequest parameter : request.getParameters()) {
            ResultDetail detail = new ResultDetail();
            detail.setOrganizationId(organizationId);
            detail.setTestResultId(resultId);
            detail.setParameterCode(
                    parameter.getParameterCode().trim().toUpperCase()
            );
            detail.setParameterName(parameter.getParameterName().trim());
            detail.setResultValue(parameter.getResultValue().trim());
            detail.setUnit(parameter.getUnit());
            detail.setReferenceRange(parameter.getReferenceRange());
            detail.setFlag(parameter.getFlag());
            correctedDetails.add(detail);
        }

        List<ResultDetail> savedDetails =
                resultDetailRepository.saveAll(correctedDetails);

        testResult.setResultStatus("CORRECTED");
        testResult.setVerifiedBy(null);
        testResult.setVerifiedAt(null);

        TestResult correctedResult =
                testResultRepository.save(testResult);

        String newPayload = createResultPayload(
                correctedResult, savedDetails
        );

        saveHistory(
                organizationId,
                resultId,
                oldPayload,
                newPayload,
                request.getReason().trim(),
                authenticatedUserId
        );

        ObjectNode oldValues = objectMapper.createObjectNode();
        oldValues.put("status", "VERIFIED");

        ObjectNode newValues = objectMapper.createObjectNode();
        newValues.put("status", "CORRECTED");

        auditService.record(
                organizationId,
                "RESULT_CORRECTED",
                "RESULT",
                resultId,
                oldValues,
                newValues,
                null
        );

        return mapToResponse(correctedResult, savedDetails);
    }

    @Transactional(readOnly = true)
    public ResultResponse getResult(
            Long organizationId,
            Long resultId) {

        organizationService.verifyOrganizationAdmin(organizationId);

        TestResult testResult = testResultRepository
                .findByIdAndOrganizationId(resultId, organizationId)
                .orElseThrow(() ->
                        new IllegalStateException("Result was not found."));

        List<ResultDetail> details =
                resultDetailRepository
                        .findAllByTestResultIdAndOrganizationId(
                                resultId, organizationId
                        );

        return mapToResponse(testResult, details);
    }

    @Transactional(readOnly = true)
    public List<ResultHistoryResponse> getResultHistory(
            Long organizationId,
            Long resultId) {

        organizationService.verifyOrganizationAdmin(organizationId);

        testResultRepository
                .findByIdAndOrganizationId(resultId, organizationId)
                .orElseThrow(() ->
                        new IllegalStateException("Result was not found."));

        List<ResultHistory> historyRecords =
                resultHistoryRepository
                        .findAllByTestResultIdAndOrganizationIdOrderByChangedAtDesc(
                                resultId,
                                organizationId
                        );

        List<ResultHistoryResponse> responses = new ArrayList<>();

        for (ResultHistory history : historyRecords) {
            ResultHistoryResponse response = new ResultHistoryResponse(
                    history.getId(),
                    history.getTestResultId(),
                    history.getOldResultPayload(),
                    history.getNewResultPayload(),
                    history.getChangeReason(),
                    history.getChangedBy(),
                    history.getChangedAt()
            );

            responses.add(response);
        }

        return responses;
    }

    private void saveHistory(
            Long organizationId,
            Long resultId,
            String oldPayload,
            String newPayload,
            String reason,
            Long changedBy) {

        ResultHistory history = new ResultHistory();
        history.setOrganizationId(organizationId);
        history.setTestResultId(resultId);
        history.setOldResultPayload(oldPayload);
        history.setNewResultPayload(newPayload);
        history.setChangeReason(reason);
        history.setChangedBy(changedBy);

        resultHistoryRepository.save(history);
    }

    private String createResultPayload(
            TestResult testResult,
            List<ResultDetail> details) {

        Map<String, Object> payload = new LinkedHashMap<>();

        payload.put("resultId", testResult.getId());
        payload.put("organizationId", testResult.getOrganizationId());
        payload.put("orderTestId", testResult.getOrderTestId());
        payload.put("resultStatus", testResult.getResultStatus());
        payload.put("enteredBy", testResult.getEnteredBy());
        payload.put("verifiedBy", testResult.getVerifiedBy());
        payload.put("verifiedAt", testResult.getVerifiedAt());

        List<Map<String, Object>> parameters = new ArrayList<>();

        for (ResultDetail detail : details) {
            Map<String, Object> parameter = new LinkedHashMap<>();

            parameter.put("parameterCode", detail.getParameterCode());
            parameter.put("parameterName", detail.getParameterName());
            parameter.put("resultValue", detail.getResultValue());
            parameter.put("unit", detail.getUnit());
            parameter.put("referenceRange", detail.getReferenceRange());
            parameter.put("flag", detail.getFlag());

            parameters.add(parameter);
        }

        payload.put("parameters", parameters);

        try {
            return objectMapper.writeValueAsString(payload);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException(
                    "Unable to create result history payload.",
                    exception
            );
        }
    }

    private void validateDuplicateParameterCodes(
            List<ResultParameterRequest> parameters) {

        Set<String> parameterCodes = new HashSet<>();

        for (ResultParameterRequest parameter : parameters) {
            String normalizedCode =
                    parameter.getParameterCode().trim().toUpperCase();

            if (!parameterCodes.add(normalizedCode)) {
                throw new IllegalArgumentException(
                        "Duplicate parameter code: " + normalizedCode);
            }
        }
    }

    private Long getAuthenticatedUserId() {

        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null
                || !(authentication.getPrincipal() instanceof Jwt)) {
            throw new OrganizationAccessDeniedException(
                    "Authentication is required.");
        }

        Jwt jwt = (Jwt) authentication.getPrincipal();

        return Long.valueOf(jwt.getSubject());
    }

    private ResultResponse mapToResponse(
            TestResult testResult,
            List<ResultDetail> details) {

        ResultResponse response = new ResultResponse();

        response.setId(testResult.getId());
        response.setOrganizationId(testResult.getOrganizationId());
        response.setOrderTestId(testResult.getOrderTestId());
        response.setResultStatus(testResult.getResultStatus());
        response.setEnteredBy(testResult.getEnteredBy());
        response.setVerifiedBy(testResult.getVerifiedBy());
        response.setVerifiedAt(testResult.getVerifiedAt());
        response.setCreatedAt(testResult.getCreatedAt());
        response.setUpdatedAt(testResult.getUpdatedAt());

        List<ResultParameterRequest> parameters = new ArrayList<>();

        for (ResultDetail detail : details) {
            ResultParameterRequest parameter =
                    new ResultParameterRequest();

            parameter.setParameterCode(detail.getParameterCode());
            parameter.setParameterName(detail.getParameterName());
            parameter.setResultValue(detail.getResultValue());
            parameter.setUnit(detail.getUnit());
            parameter.setReferenceRange(detail.getReferenceRange());
            parameter.setFlag(detail.getFlag());

            parameters.add(parameter);
        }

        response.setParameters(parameters);

        return response;
    }
}
