
package com.diagnosticlab.result.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;

import com.diagnosticlab.iam.service.OrganizationService;
import com.diagnosticlab.order.domain.OrderTest;
import com.diagnosticlab.order.domain.TestOrder;
import com.diagnosticlab.order.repository.OrderTestRepository;
import com.diagnosticlab.order.repository.TestOrderRepository;
import com.diagnosticlab.result.domain.TestResult;
import com.diagnosticlab.result.dto.CreateResultRequest;
import com.diagnosticlab.result.dto.ResultParameterRequest;
import com.diagnosticlab.result.dto.ResultResponse;
import com.diagnosticlab.result.repository.ResultDetailRepository;
import com.diagnosticlab.result.repository.ResultHistoryRepository;
import com.diagnosticlab.result.repository.TestResultRepository;
import com.diagnosticlab.sample.domain.Sample;
import com.diagnosticlab.sample.repository.SampleOrderTestRepository;
import com.diagnosticlab.sample.repository.SampleRepository;

@ExtendWith(MockitoExtension.class)
class ResultServiceTest {

    @Mock
    private TestResultRepository testResultRepository;

    @Mock
    private ResultDetailRepository resultDetailRepository;

    @Mock
    private ResultHistoryRepository resultHistoryRepository;

    @Mock
    private SampleRepository sampleRepository;

    @Mock
    private SampleOrderTestRepository sampleOrderTestRepository;

    @Mock
    private TestOrderRepository testOrderRepository;

    @Mock
    private OrderTestRepository orderTestRepository;

    @Mock
    private OrganizationService organizationService;

    @InjectMocks
    private ResultService resultService;

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    private void authenticateUser() {
        Jwt jwt = Jwt.withTokenValue("test-token")
                .header("alg", "none")
                .subject("7")
                .build();

        var authentication =
                new UsernamePasswordAuthenticationToken(jwt, null);

        SecurityContextHolder.getContext()
                .setAuthentication(authentication);
    }

    private Sample createSample(Long sampleId, Long organizationId, Long orderId) {
        Sample sample = mock(Sample.class);
        lenient().when(sample.getId()).thenReturn(sampleId);
        lenient().when(sample.getOrganizationId()).thenReturn(organizationId);
        lenient().when(sample.getOrderId()).thenReturn(orderId);
        lenient().when(sample.getStatus()).thenReturn("IN_PROCESS");
        return sample;
    }
    private ResultParameterRequest createParameter() {
        ResultParameterRequest parameter = new ResultParameterRequest();
        parameter.setParameterCode("hb");
        parameter.setParameterName("Hemoglobin");
        parameter.setResultValue("14");
        parameter.setUnit("g/dL");
        parameter.setReferenceRange("12-16");
        parameter.setFlag("NORMAL");

        return parameter;
    }

    @Test
    void shouldCreateResultSuccessfully() {
        authenticateUser();

        Long organizationId = 9L;
        Long orderId = 3L;
        Long orderTestId = 4L;
        Long sampleId = 3L;

        TestOrder testOrder = new TestOrder();

        OrderTest orderTest = new OrderTest();
        orderTest.setOrganizationId(organizationId);
        orderTest.setOrderId(orderId);
        orderTest.setStatus("PENDING");

        Sample sample = createSample(sampleId, organizationId, orderId);

        CreateResultRequest request = new CreateResultRequest();
        request.setSampleId(sampleId);
        request.setParameters(List.of(createParameter()));

        when(testOrderRepository.findByIdAndOrganizationId(orderId, organizationId))
                .thenReturn(Optional.of(testOrder));

        when(orderTestRepository.findByIdAndOrderIdAndOrganizationId(
                orderTestId, orderId, organizationId))
                .thenReturn(Optional.of(orderTest));

        when(sampleRepository.findByIdAndOrganizationId(sampleId, organizationId))
                .thenReturn(Optional.of(sample));

        when(sampleOrderTestRepository
                .existsByOrganizationIdAndSampleIdAndOrderTestId(
                        organizationId, sampleId, orderTestId))
                .thenReturn(true);

        when(testResultRepository.existsByOrganizationIdAndOrderTestId(
                organizationId, orderTestId))
                .thenReturn(false);

        when(testResultRepository.save(any(TestResult.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        when(resultDetailRepository.saveAll(any()))
                .thenAnswer(invocation -> invocation.getArgument(0));

        ResultResponse response = resultService.createResult(
                organizationId, orderId, orderTestId, request);

        assertNotNull(response);
        assertEquals(organizationId, response.getOrganizationId());
        assertEquals("ENTERED", response.getResultStatus());
        assertEquals(7L, response.getEnteredBy());
        assertEquals(1, response.getParameters().size());
        assertEquals("HB", response.getParameters().get(0).getParameterCode());

        verify(testResultRepository).save(any(TestResult.class));
        verify(resultDetailRepository).saveAll(any());
    }

    @Test
    void shouldRejectDuplicateResult() {
        Long organizationId = 9L;
        Long orderId = 3L;
        Long orderTestId = 4L;
        Long sampleId = 3L;

        TestOrder testOrder = new TestOrder();

        OrderTest orderTest = new OrderTest();
        orderTest.setStatus("PENDING");

        Sample sample = createSample(sampleId, organizationId, orderId);

        CreateResultRequest request = new CreateResultRequest();
        request.setSampleId(sampleId);
        request.setParameters(List.of(createParameter()));

        when(testOrderRepository.findByIdAndOrganizationId(orderId, organizationId))
                .thenReturn(Optional.of(testOrder));

        when(orderTestRepository.findByIdAndOrderIdAndOrganizationId(
                orderTestId, orderId, organizationId))
                .thenReturn(Optional.of(orderTest));

        when(sampleRepository.findByIdAndOrganizationId(sampleId, organizationId))
                .thenReturn(Optional.of(sample));

        when(sampleOrderTestRepository
                .existsByOrganizationIdAndSampleIdAndOrderTestId(
                        organizationId, sampleId, orderTestId))
                .thenReturn(true);

        when(testResultRepository.existsByOrganizationIdAndOrderTestId(
                organizationId, orderTestId))
                .thenReturn(true);

        assertThrows(IllegalStateException.class,
                () -> resultService.createResult(
                        organizationId, orderId, orderTestId, request));

        verify(testResultRepository, never()).save(any());
    }

    @Test
    void shouldRejectResultForCancelledOrderTest() {
        Long organizationId = 9L;
        Long orderId = 3L;
        Long orderTestId = 4L;

        TestOrder testOrder = new TestOrder();

        OrderTest orderTest = new OrderTest();
        orderTest.setStatus("CANCELLED");

        when(testOrderRepository.findByIdAndOrganizationId(orderId, organizationId))
                .thenReturn(Optional.of(testOrder));

        when(orderTestRepository.findByIdAndOrderIdAndOrganizationId(
                orderTestId, orderId, organizationId))
                .thenReturn(Optional.of(orderTest));

        assertThrows(IllegalStateException.class,
                () -> resultService.createResult(
                        organizationId, orderId, orderTestId,
                        new CreateResultRequest()));

        verify(testResultRepository, never()).save(any());
    }
}
