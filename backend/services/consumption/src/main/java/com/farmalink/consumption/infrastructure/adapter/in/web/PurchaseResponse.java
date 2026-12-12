package com.farmalink.consumption.infrastructure.adapter.in.web;

import com.farmalink.consumption.domain.model.Purchase;
import com.farmalink.consumption.domain.model.PurchaseStatus;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record PurchaseResponse(
        String id,
        String companyId,
        String pharmacyId,
        String branchId,
        String employeeId,
        BigDecimal total,
        Instant occurredAt,
        String period,
        PurchaseStatus status,
        String registeredBy,
        String voidReason,
        List<PurchaseItemResponse> items
) {
    public static PurchaseResponse fromDomain(Purchase purchase) {
        List<PurchaseItemResponse> itemDtos = purchase.getItems().stream()
                .map(PurchaseItemResponse::fromDomain)
                .toList();
        return new PurchaseResponse(
                purchase.getId(),
                purchase.getCompanyId(),
                purchase.getPharmacyId(),
                purchase.getBranchId(),
                purchase.getEmployeeId(),
                purchase.getTotal(),
                purchase.getOccurredAt(),
                purchase.getPeriod(),
                purchase.getStatus(),
                purchase.getRegisteredBy(),
                purchase.getVoidReason(),
                itemDtos
        );
    }
}
