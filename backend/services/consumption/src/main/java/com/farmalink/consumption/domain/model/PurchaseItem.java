package com.farmalink.consumption.domain.model;

import java.math.BigDecimal;
import java.math.RoundingMode;

public class PurchaseItem {

    private final Long id;
    private final String productId;
    private final String name;
    private final String category;
    private final int qty;
    private final BigDecimal unitPrice;

    public PurchaseItem(
            Long id,
            String productId,
            String name,
            String category,
            int qty,
            BigDecimal unitPrice
    ) {
        this.id = id;
        this.productId = requireNonBlank(productId, "productId is required");
        this.name = requireNonBlank(name, "name is required");
        this.category = requireNonBlank(category, "category is required");
        if (qty <= 0) {
            throw new IllegalArgumentException("qty must be greater than 0");
        }
        this.qty = qty;
        if (unitPrice == null || unitPrice.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("unitPrice must be greater than or equal to 0");
        }
        this.unitPrice = unitPrice.setScale(2, RoundingMode.HALF_UP);
    }

    public BigDecimal lineTotal() {
        return unitPrice.multiply(BigDecimal.valueOf(qty)).setScale(2, RoundingMode.HALF_UP);
    }

    public Long getId() {
        return id;
    }

    public String getProductId() {
        return productId;
    }

    public String getName() {
        return name;
    }

    public String getCategory() {
        return category;
    }

    public int getQty() {
        return qty;
    }

    public BigDecimal getUnitPrice() {
        return unitPrice;
    }

    private static String requireNonBlank(String value, String message) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(message);
        }
        return value.trim();
    }
}
