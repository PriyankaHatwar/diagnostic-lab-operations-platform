
package com.diagnosticlab.order.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record CreateOrderItemRequest(

        @NotNull
        @Positive
        Long testId,

        @NotNull
        @Positive
        Integer quantity

) {
}
