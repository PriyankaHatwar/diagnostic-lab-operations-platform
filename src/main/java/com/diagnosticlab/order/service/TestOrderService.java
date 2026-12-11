
package com.diagnosticlab.order.service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import com.diagnosticlab.audit.service.AuditService;
import com.diagnosticlab.common.exception.BranchNotFoundException;
import com.diagnosticlab.common.exception.DiagnosticTestNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.diagnosticlab.catalog.domain.DiagnosticTest;
import com.diagnosticlab.catalog.repository.DiagnosticTestRepository;
import com.diagnosticlab.common.exception.PatientNotFoundException;
import com.diagnosticlab.iam.domain.Branch;
import com.diagnosticlab.iam.repository.BranchRepository;
import com.diagnosticlab.iam.service.OrganizationService;
import com.diagnosticlab.order.domain.OrderTest;
import com.diagnosticlab.order.domain.TestOrder;
import com.diagnosticlab.order.dto.CreateOrderItemRequest;
import com.diagnosticlab.order.dto.CreateOrderRequest;
import com.diagnosticlab.order.dto.OrderItemResponse;
import com.diagnosticlab.order.dto.OrderResponse;
import com.diagnosticlab.order.repository.OrderTestRepository;
import com.diagnosticlab.order.repository.TestOrderRepository;
import com.diagnosticlab.patient.domain.Patient;
import com.diagnosticlab.patient.repository.PatientRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;

@Service
public class TestOrderService {

    private final TestOrderRepository testOrderRepository;
    private final OrderTestRepository orderTestRepository;
    private final PatientRepository patientRepository;
    private final BranchRepository branchRepository;
    private final DiagnosticTestRepository diagnosticTestRepository;
    private final OrganizationService organizationService;
    private final AuditService auditService;
    private final ObjectMapper objectMapper;

    public TestOrderService(
            TestOrderRepository testOrderRepository,
            OrderTestRepository orderTestRepository,
            PatientRepository patientRepository,
            BranchRepository branchRepository,
            DiagnosticTestRepository diagnosticTestRepository,
            OrganizationService organizationService,
            AuditService auditService,
            ObjectMapper objectMapper) {

        this.testOrderRepository = testOrderRepository;
        this.orderTestRepository = orderTestRepository;
        this.patientRepository = patientRepository;
        this.branchRepository = branchRepository;
        this.diagnosticTestRepository = diagnosticTestRepository;
        this.organizationService = organizationService;
        this.auditService = auditService;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public OrderResponse createOrder(
            Long organizationId,
            CreateOrderRequest request) {

        organizationService.verifyOrganizationAdmin(organizationId);

        Branch branch = branchRepository
                .findByIdAndOrganization_Id(
                        request.branchId(), organizationId)
                .orElseThrow(() ->
                new BranchNotFoundException("Branch not found"));

        if (!"ACTIVE".equals(branch.getStatus())) {
            throw new IllegalStateException("Branch is not active");
        }

        Patient patient = patientRepository
                .findByIdAndOrganizationId(
                        request.patientId(), organizationId)
                .orElseThrow(() ->
                        new PatientNotFoundException("Patient not found"));

        if (!"ACTIVE".equals(patient.getStatus())) {
            throw new IllegalStateException("Patient is not active");
        }

        Set<Long> requestedTestIds = new HashSet<>();

        for (CreateOrderItemRequest item : request.tests()) {
            if (!requestedTestIds.add(item.testId())) {
                throw new IllegalStateException(
                        "Duplicate tests are not allowed in an order");
            }
        }

        TestOrder order = new TestOrder();
        order.setOrganizationId(organizationId);
        order.setBranchId(branch.getId());
        order.setPatientId(patient.getId());
        order.setOrderNumber(generateOrderNumber(organizationId));
        order.setOrderDate(LocalDateTime.now());
        order.setStatus("CREATED");

        BigDecimal totalAmount = BigDecimal.ZERO;
        List<OrderTest> orderItems = new ArrayList<>();

        for (CreateOrderItemRequest item : request.tests()) {

            DiagnosticTest diagnosticTest = diagnosticTestRepository
                    .findByIdAndOrganizationId(
                            item.testId(), organizationId)
                    .orElseThrow(() ->
                    new DiagnosticTestNotFoundException(
                            "Diagnostic test not found: "
                                    + item.testId()));

            if (!"ACTIVE".equals(diagnosticTest.getStatus())) {
                throw new IllegalStateException(
                        "Diagnostic test is not active: "
                                + diagnosticTest.getTestName());
            }

            BigDecimal unitPrice = diagnosticTest.getPrice();

            BigDecimal subtotal = unitPrice.multiply(
                    BigDecimal.valueOf(item.quantity()));

            OrderTest orderTest = new OrderTest();
            orderTest.setOrganizationId(organizationId);
            orderTest.setTestId(diagnosticTest.getId());
            orderTest.setTestNameSnapshot(diagnosticTest.getTestName());
            orderTest.setUnitPrice(unitPrice);
            orderTest.setQuantity(item.quantity());
            orderTest.setSubtotal(subtotal);
            orderTest.setStatus("PENDING");

            totalAmount = totalAmount.add(subtotal);
            orderItems.add(orderTest);
        }

        order.setTotalAmount(totalAmount);

        TestOrder savedOrder = testOrderRepository.save(order);

        for (OrderTest orderTest : orderItems) {
            orderTest.setOrderId(savedOrder.getId());
        }

        orderTestRepository.saveAll(orderItems);

        ObjectNode newValues = objectMapper.createObjectNode();
        newValues.put("status", savedOrder.getStatus());

        auditService.record(
                organizationId,
                "TEST_ORDER_CREATED",
                "TEST_ORDER",
                savedOrder.getId(),
                null,
                newValues,
                null
        );

        return mapToResponse(savedOrder, orderItems);
    }

    @Transactional(readOnly = true)
    public OrderResponse getOrder(
            Long organizationId,
            Long orderId) {

        organizationService.verifyOrganizationAdmin(organizationId);

        TestOrder order = testOrderRepository
                .findByIdAndOrganizationId(orderId, organizationId)
                .orElseThrow(() ->
                        new IllegalStateException("Order not found"));

        List<OrderTest> items = orderTestRepository
                .findAllByOrderIdAndOrganizationId(
                        orderId, organizationId);

        return mapToResponse(order, items);
    }

    @Transactional(readOnly = true)
    public List<OrderResponse> getOrders(Long organizationId) {

        organizationService.verifyOrganizationAdmin(organizationId);

        List<TestOrder> orders = testOrderRepository
                .findAllByOrganizationId(organizationId);

        return orders.stream()
                .map(order -> {
                    List<OrderTest> items = orderTestRepository
                            .findAllByOrderIdAndOrganizationId(
                                    order.getId(), organizationId);

                    return mapToResponse(order, items);
                })
                .toList();
    }

    private String generateOrderNumber(Long organizationId) {

        String orderNumber;

        do {
            orderNumber = "ORD-" + UUID.randomUUID()
                    .toString()
                    .replace("-", "")
                    .substring(0, 12)
                    .toUpperCase();

        } while (testOrderRepository
                .existsByOrganizationIdAndOrderNumber(
                        organizationId, orderNumber));

        return orderNumber;
    }

    private OrderResponse mapToResponse(
            TestOrder order,
            List<OrderTest> items) {

        List<OrderItemResponse> itemResponses = items.stream()
                .map(item -> new OrderItemResponse(
                        item.getTestId(),
                        item.getTestNameSnapshot(),
                        item.getUnitPrice(),
                        item.getQuantity(),
                        item.getSubtotal(),
                        item.getStatus()))
                .toList();

        return new OrderResponse(
                order.getId(),
                order.getBranchId(),
                order.getPatientId(),
                order.getOrderNumber(),
                order.getOrderDate(),
                order.getStatus(),
                order.getTotalAmount(),
                itemResponses);
    }
}
