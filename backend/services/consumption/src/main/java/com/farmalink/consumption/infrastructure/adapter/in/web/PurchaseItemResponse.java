package com.farmalink.consumption.infrastructure.adapter.in.web;

import com.farmalink.consumption.domain.model.PurchaseItem;
import java.math.BigDecimal;

public record PurchaseItemResponse(
        Long id,
        String productId,
        String name,
        String category,
        int qty,
        BigDecimal unitPrice,
        BigDecimal lineTotal
) {
    public static PurchaseItemResponse fromDomain(PurchaseItem item) {
        return new PurchaseItemResponse(
                item.getId(),
                item.getProductId(),
                item.getName(),
                item.getCategory(),
                item.getQty(),
                item.getUnitPrice(),
                item.lineTotal()
        );
    }
}
