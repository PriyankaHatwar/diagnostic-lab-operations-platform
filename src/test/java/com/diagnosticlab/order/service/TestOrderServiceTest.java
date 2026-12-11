
package com.diagnosticlab.order.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.never;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.diagnosticlab.audit.service.AuditService;
import com.diagnosticlab.catalog.domain.DiagnosticTest;
import com.diagnosticlab.catalog.repository.DiagnosticTestRepository;
import com.diagnosticlab.common.exception.BranchNotFoundException;
import com.diagnosticlab.iam.domain.Branch;
import com.diagnosticlab.iam.repository.BranchRepository;
import com.diagnosticlab.iam.service.OrganizationService;
import com.diagnosticlab.order.domain.TestOrder;
import com.diagnosticlab.order.dto.CreateOrderItemRequest;
import com.diagnosticlab.order.dto.CreateOrderRequest;
import com.diagnosticlab.order.dto.OrderResponse;
import com.diagnosticlab.order.repository.OrderTestRepository;
import com.diagnosticlab.order.repository.TestOrderRepository;
import com.diagnosticlab.patient.domain.Patient;
import com.diagnosticlab.patient.repository.PatientRepository;

@ExtendWith(MockitoExtension.class)
class TestOrderServiceTest {

    @Mock
    private TestOrderRepository testOrderRepository;

    @Mock
    private OrderTestRepository orderTestRepository;

    @Mock
    private PatientRepository patientRepository;

    @Mock
    private BranchRepository branchRepository;

    @Mock
    private DiagnosticTestRepository diagnosticTestRepository;

    @Mock
    private OrganizationService organizationService;

    @Mock
    private AuditService auditService;

    @Spy
    private ObjectMapper objectMapper = new ObjectMapper();

    @InjectMocks
    private TestOrderService testOrderService;

    @Test
    void shouldCreateOrderSuccessfully() {

        Long organizationId = 1L;
        Long branchId = 10L;
        Long patientId = 20L;
        Long testId = 30L;

        Branch branch = mock(Branch.class);
        when(branch.getId()).thenReturn(branchId);
        when(branch.getStatus()).thenReturn("ACTIVE");

        Patient patient = mock(Patient.class);
        when(patient.getStatus()).thenReturn("ACTIVE");

        DiagnosticTest diagnosticTest = mock(DiagnosticTest.class);
        when(diagnosticTest.getId()).thenReturn(testId);
        when(diagnosticTest.getTestName()).thenReturn("CBC");
        when(diagnosticTest.getPrice())
                .thenReturn(new BigDecimal("500.00"));
        when(diagnosticTest.getStatus()).thenReturn("ACTIVE");

        CreateOrderRequest request = new CreateOrderRequest(
                branchId,
                patientId,
                List.of(new CreateOrderItemRequest(testId, 2))
        );

        when(branchRepository.findByIdAndOrganization_Id(
                branchId, organizationId))
                .thenReturn(Optional.of(branch));

        when(patientRepository.findByIdAndOrganizationId(
                patientId, organizationId))
                .thenReturn(Optional.of(patient));

        when(diagnosticTestRepository.findByIdAndOrganizationId(
                testId, organizationId))
                .thenReturn(Optional.of(diagnosticTest));

        when(testOrderRepository.existsByOrganizationIdAndOrderNumber(
                any(Long.class), any(String.class)))
                .thenReturn(false);

        TestOrder savedOrder = mock(TestOrder.class);
        when(savedOrder.getId()).thenReturn(100L);
        when(savedOrder.getBranchId()).thenReturn(branchId);
        when(savedOrder.getPatientId()).thenReturn(patientId);
        when(savedOrder.getOrderNumber()).thenReturn("ORD-TEST123456");
        when(savedOrder.getOrderDate()).thenReturn(LocalDateTime.now());
        when(savedOrder.getStatus()).thenReturn("CREATED");
        when(savedOrder.getTotalAmount())
                .thenReturn(new BigDecimal("1000.00"));

        when(testOrderRepository.save(any(TestOrder.class)))
                .thenReturn(savedOrder);

        OrderResponse response =
                testOrderService.createOrder(organizationId, request);

        assertEquals(100L, response.id());
        assertEquals("CREATED", response.status());
        assertEquals(new BigDecimal("1000.00"), response.totalAmount());
        assertEquals(1, response.items().size());
        assertEquals("CBC", response.items().get(0).testName());
        assertEquals(2, response.items().get(0).quantity());
        assertEquals(new BigDecimal("1000.00"),
                response.items().get(0).subtotal());

        verify(organizationService)
                .verifyOrganizationAdmin(organizationId);
        verify(testOrderRepository).save(any(TestOrder.class));
        verify(orderTestRepository).saveAll(any());

        verify(auditService).record(
                org.mockito.ArgumentMatchers.eq(organizationId),
                org.mockito.ArgumentMatchers.eq("TEST_ORDER_CREATED"),
                org.mockito.ArgumentMatchers.eq("TEST_ORDER"),
                org.mockito.ArgumentMatchers.eq(100L),
                org.mockito.ArgumentMatchers.isNull(),
                any(),
                org.mockito.ArgumentMatchers.isNull()
        );
    }

    @Test
    void shouldRejectOrderWhenBranchDoesNotExist() {

        Long organizationId = 1L;
        Long branchId = 10L;

        CreateOrderRequest request = new CreateOrderRequest(
                branchId,
                20L,
                List.of(new CreateOrderItemRequest(30L, 1))
        );

        when(branchRepository.findByIdAndOrganization_Id(
                branchId, organizationId))
                .thenReturn(Optional.empty());

        assertThrows(BranchNotFoundException.class, () ->
                testOrderService.createOrder(organizationId, request)
        );

        verify(testOrderRepository, never()).save(any(TestOrder.class));
    }

    @Test
    void shouldRejectOrderWhenPatientIsInactive() {

        Long organizationId = 1L;

        Branch branch = mock(Branch.class);
        when(branch.getStatus()).thenReturn("ACTIVE");

        Patient patient = mock(Patient.class);
        when(patient.getStatus()).thenReturn("INACTIVE");

        CreateOrderRequest request = new CreateOrderRequest(
                10L,
                20L,
                List.of(new CreateOrderItemRequest(30L, 1))
        );

        when(branchRepository.findByIdAndOrganization_Id(
                10L, organizationId))
                .thenReturn(Optional.of(branch));

        when(patientRepository.findByIdAndOrganizationId(
                20L, organizationId))
                .thenReturn(Optional.of(patient));

        assertThrows(IllegalStateException.class,
                () -> testOrderService.createOrder(
                        organizationId, request));

        verify(testOrderRepository, never()).save(any(TestOrder.class));
    }

    @Test
    void shouldRejectInactiveDiagnosticTest() {

        Long organizationId = 1L;

        Branch branch = mock(Branch.class);
        when(branch.getStatus()).thenReturn("ACTIVE");

        Patient patient = mock(Patient.class);
        when(patient.getStatus()).thenReturn("ACTIVE");

        DiagnosticTest diagnosticTest = mock(DiagnosticTest.class);
        when(diagnosticTest.getStatus()).thenReturn("INACTIVE");
        when(diagnosticTest.getTestName()).thenReturn("CBC");

        CreateOrderRequest request = new CreateOrderRequest(
                10L,
                20L,
                List.of(new CreateOrderItemRequest(30L, 1))
        );

        when(branchRepository.findByIdAndOrganization_Id(
                10L, organizationId))
                .thenReturn(Optional.of(branch));

        when(patientRepository.findByIdAndOrganizationId(
                20L, organizationId))
                .thenReturn(Optional.of(patient));

        when(diagnosticTestRepository.findByIdAndOrganizationId(
                30L, organizationId))
                .thenReturn(Optional.of(diagnosticTest));

        assertThrows(IllegalStateException.class,
                () -> testOrderService.createOrder(
                        organizationId, request));

        verify(testOrderRepository, never()).save(any(TestOrder.class));
    }

    @Test
    void shouldRejectDuplicateTestsInSameOrder() {

        Long organizationId = 1L;

        Branch branch = mock(Branch.class);
        when(branch.getStatus()).thenReturn("ACTIVE");

        Patient patient = mock(Patient.class);
        when(patient.getStatus()).thenReturn("ACTIVE");

        CreateOrderRequest request = new CreateOrderRequest(
                10L,
                20L,
                List.of(
                        new CreateOrderItemRequest(30L, 1),
                        new CreateOrderItemRequest(30L, 2)
                )
        );

        when(branchRepository.findByIdAndOrganization_Id(
                10L, organizationId))
                .thenReturn(Optional.of(branch));

        when(patientRepository.findByIdAndOrganizationId(
                20L, organizationId))
                .thenReturn(Optional.of(patient));

        assertThrows(IllegalStateException.class,
                () -> testOrderService.createOrder(
                        organizationId, request));

        verify(testOrderRepository, never()).save(any(TestOrder.class));
    }
}
