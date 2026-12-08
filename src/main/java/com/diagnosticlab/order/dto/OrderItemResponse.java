package com.diagnosticlab.order.dto;

import java.math.BigDecimal;

public record OrderItemResponse(
        Long testId,
        String testName,
        BigDecimal unitPrice,
        Integer quantity,
        BigDecimal subtotal,
        String status
) {}