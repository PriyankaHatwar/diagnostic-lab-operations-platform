
package com.diagnosticlab.order.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.diagnosticlab.order.dto.CreateOrderRequest;
import com.diagnosticlab.order.dto.OrderResponse;
import com.diagnosticlab.order.service.TestOrderService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/organizations/{organizationId}/orders")
public class TestOrderController {

    private final TestOrderService testOrderService;

    public TestOrderController(TestOrderService testOrderService) {
        this.testOrderService = testOrderService;
    }

    @PostMapping
    public ResponseEntity<OrderResponse> createOrder(
            @PathVariable Long organizationId,
            @Valid @RequestBody CreateOrderRequest request) {

        OrderResponse response = testOrderService.createOrder(
                organizationId, request);

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/{orderId}")
    public ResponseEntity<OrderResponse> getOrder(
            @PathVariable Long organizationId,
            @PathVariable Long orderId) {

        return ResponseEntity.ok(
                testOrderService.getOrder(organizationId, orderId));
    }

    @GetMapping
    public ResponseEntity<List<OrderResponse>> getOrders(
            @PathVariable Long organizationId) {

        return ResponseEntity.ok(
                testOrderService.getOrders(organizationId));
    }
}
