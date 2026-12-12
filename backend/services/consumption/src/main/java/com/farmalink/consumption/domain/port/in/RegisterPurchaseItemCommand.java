package com.farmalink.consumption.domain.port.in;

import java.math.BigDecimal;

public record RegisterPurchaseItemCommand(
        String productId,
        String name,
        String category,
        int qty,
        BigDecimal unitPrice
) {
}
