package com.farmalink.consumption.infrastructure.adapter.in.web;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record CreatePurchaseRequest(
        @Size(max = 20) String id,
        @NotBlank @Size(max = 20) String companyId,
        @NotBlank @Size(max = 20) String pharmacyId,
        @NotBlank @Size(max = 20) String branchId,
        @NotBlank @Size(max = 20) String employeeId,
        @DecimalMin(value = "0.01", inclusive = true) BigDecimal total,
        Instant occurredAt,
        @Size(max = 7) String period,
        @Size(max = 120) String registeredBy,
        @NotEmpty @Valid List<PurchaseItemRequest> items
) {
}
