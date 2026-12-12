package com.farmalink.consumption.infrastructure.adapter.in.web;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public record PurchaseItemRequest(
        @NotBlank @Size(max = 20) String productId,
        @NotBlank @Size(max = 160) String name,
        @NotBlank @Size(max = 60) String category,
        @Min(1) int qty,
        @NotNull @DecimalMin(value = "0.00", inclusive = true) BigDecimal unitPrice
) {
}
