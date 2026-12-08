
package com.diagnosticlab.sample.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.never;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.diagnosticlab.catalog.domain.DiagnosticTest;
import com.diagnosticlab.catalog.repository.DiagnosticTestRepository;
import com.diagnosticlab.iam.service.OrganizationService;
import com.diagnosticlab.order.domain.OrderTest;
import com.diagnosticlab.order.domain.TestOrder;
import com.diagnosticlab.order.repository.OrderTestRepository;
import com.diagnosticlab.order.repository.TestOrderRepository;
import com.diagnosticlab.sample.domain.Sample;
import com.diagnosticlab.sample.repository.SampleOrderTestRepository;
import com.diagnosticlab.sample.repository.SampleRepository;
import com.diagnosticlab.sample.dto.CreateSampleRequest;
import com.diagnosticlab.sample.dto.SampleResponse;
import com.diagnosticlab.sample.dto.UpdateSampleStatusRequest;

@ExtendWith(MockitoExtension.class)
class SampleServiceTest {

    @Mock
    private SampleRepository sampleRepository;

    @Mock
    private SampleOrderTestRepository sampleOrderTestRepository;

    @Mock
    private TestOrderRepository testOrderRepository;

    @Mock
    private OrderTestRepository orderTestRepository;

    @Mock
    private DiagnosticTestRepository diagnosticTestRepository;

    @Mock
    private OrganizationService organizationService;

    @InjectMocks
    private SampleService sampleService;

    private CreateSampleRequest createRequest() {
        CreateSampleRequest request = new CreateSampleRequest();
        request.setOrderId(100L);
        request.setSampleCode("SMP-001");
        request.setSampleType("BLOOD");
        request.setOrderTestIds(List.of(201L));
        return request;
    }

    @Test
    void shouldCreateSampleSuccessfully() {

        Long organizationId = 1L;
        CreateSampleRequest request = createRequest();

        TestOrder order = mock(TestOrder.class);
        when(order.getId()).thenReturn(100L);

        OrderTest orderTest = mock(OrderTest.class);
        when(orderTest.getId()).thenReturn(201L);
        when(orderTest.getTestId()).thenReturn(301L);
        when(orderTest.getStatus()).thenReturn("PENDING");

        DiagnosticTest diagnosticTest = mock(DiagnosticTest.class);
        when(diagnosticTest.getSampleType()).thenReturn("BLOOD");

        Sample savedSample = mock(Sample.class);
        when(savedSample.getId()).thenReturn(501L);
        when(savedSample.getOrganizationId()).thenReturn(organizationId);
        when(savedSample.getOrderId()).thenReturn(100L);
        when(savedSample.getSampleCode()).thenReturn("SMP-001");
        when(savedSample.getSampleType()).thenReturn("BLOOD");
        when(savedSample.getStatus()).thenReturn("COLLECTED");

        when(testOrderRepository.findByIdAndOrganizationId(
                100L, organizationId))
                .thenReturn(Optional.of(order));

        when(orderTestRepository.findByIdAndOrderIdAndOrganizationId(
                201L, 100L, organizationId))
                .thenReturn(Optional.of(orderTest));

        when(diagnosticTestRepository.findByIdAndOrganizationId(
                301L, organizationId))
                .thenReturn(Optional.of(diagnosticTest));

        when(sampleRepository.save(any(Sample.class)))
                .thenReturn(savedSample);

        when(sampleOrderTestRepository
                .findAllBySampleIdAndOrganizationId(501L, organizationId))
                .thenReturn(List.of());

        SampleResponse response =
                sampleService.createSample(organizationId, request);

        assertEquals(501L, response.getId());
        assertEquals("SMP-001", response.getSampleCode());
        assertEquals("COLLECTED", response.getStatus());

        verify(organizationService)
                .verifyOrganizationAdmin(organizationId);

        verify(sampleRepository).save(any(Sample.class));

        verify(sampleOrderTestRepository)
                .save(any(com.diagnosticlab.sample.domain.SampleOrderTest.class));
    }

    @Test
    void shouldRejectDuplicateOrderTestIds() {

        Long organizationId = 1L;
        CreateSampleRequest request = createRequest();
        request.setOrderTestIds(List.of(201L, 201L));

        TestOrder order = mock(TestOrder.class);

        when(testOrderRepository.findByIdAndOrganizationId(
                100L, organizationId))
                .thenReturn(Optional.of(order));

        assertThrows(IllegalStateException.class,
                () -> sampleService.createSample(organizationId, request));

        verify(sampleRepository, never()).save(any(Sample.class));
    }

    @Test
    void shouldRejectCancelledOrderTest() {

        Long organizationId = 1L;
        CreateSampleRequest request = createRequest();

        TestOrder order = mock(TestOrder.class);
        when(order.getId()).thenReturn(100L);

        OrderTest orderTest = mock(OrderTest.class);
        when(orderTest.getStatus()).thenReturn("CANCELLED");

        when(testOrderRepository.findByIdAndOrganizationId(
                100L, organizationId))
                .thenReturn(Optional.of(order));

        when(orderTestRepository.findByIdAndOrderIdAndOrganizationId(
                201L, 100L, organizationId))
                .thenReturn(Optional.of(orderTest));

        assertThrows(IllegalStateException.class,
                () -> sampleService.createSample(organizationId, request));

        verify(sampleRepository, never()).save(any(Sample.class));
    }

    @Test
    void shouldRejectSampleTypeMismatch() {

        Long organizationId = 1L;
        CreateSampleRequest request = createRequest();

        TestOrder order = mock(TestOrder.class);
        when(order.getId()).thenReturn(100L);

        OrderTest orderTest = mock(OrderTest.class);
        when(orderTest.getTestId()).thenReturn(301L);
        when(orderTest.getStatus()).thenReturn("PENDING");

        DiagnosticTest diagnosticTest = mock(DiagnosticTest.class);
        when(diagnosticTest.getSampleType()).thenReturn("URINE");

        when(testOrderRepository.findByIdAndOrganizationId(
                100L, organizationId))
                .thenReturn(Optional.of(order));

        when(orderTestRepository.findByIdAndOrderIdAndOrganizationId(
                201L, 100L, organizationId))
                .thenReturn(Optional.of(orderTest));

        when(diagnosticTestRepository.findByIdAndOrganizationId(
                301L, organizationId))
                .thenReturn(Optional.of(diagnosticTest));

        assertThrows(IllegalStateException.class,
                () -> sampleService.createSample(organizationId, request));

        verify(sampleRepository, never()).save(any(Sample.class));
    }

    @Test
    void shouldRejectInvalidStatusTransition() {

        Long organizationId = 1L;
        Sample sample = mock(Sample.class);

        when(sample.getStatus()).thenReturn("COLLECTED");

        when(sampleRepository.findByIdAndOrganizationId(
                501L, organizationId))
                .thenReturn(Optional.of(sample));

        UpdateSampleStatusRequest request =
                new UpdateSampleStatusRequest();

        request.setStatus("IN_PROCESS");

        assertThrows(IllegalStateException.class,
                () -> sampleService.updateSampleStatus(
                        organizationId, 501L, request));

        verify(sampleRepository, never()).save(any(Sample.class));
    }

    @Test
    void shouldRequireRejectionReason() {

        Long organizationId = 1L;
        Sample sample = mock(Sample.class);

        when(sample.getStatus()).thenReturn("COLLECTED");

        when(sampleRepository.findByIdAndOrganizationId(
                501L, organizationId))
                .thenReturn(Optional.of(sample));

        UpdateSampleStatusRequest request =
                new UpdateSampleStatusRequest();

        request.setStatus("REJECTED");

        assertThrows(IllegalStateException.class,
                () -> sampleService.updateSampleStatus(
                        organizationId, 501L, request));

        verify(sampleRepository, never()).save(any(Sample.class));
    }
}
