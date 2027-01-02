package com.farmalink.catalog.domain.model;

import java.math.BigDecimal;
import java.math.RoundingMode;

public record Product(
        String id,
        String pharmacyId,
        String sku,
        String name,
        String category,
        BigDecimal price,
        int stock,
        boolean requiresPrescription,
        boolean active
) {
    /** La farmacia solo puede cambiar precio, existencias y estado. */
    public Product withInventory(BigDecimal newPrice, int newStock, boolean newActive) {
        if (newPrice == null || newPrice.signum() <= 0) {
            throw new IllegalArgumentException("Price must be greater than zero");
        }
        BigDecimal rounded = newPrice.setScale(2, RoundingMode.HALF_UP);
        if (rounded.signum() <= 0) {
            throw new IllegalArgumentException("Price must be at least 0.01");
        }
        if (newStock < 0) {
            throw new IllegalArgumentException("Stock cannot be negative");
        }
        return new Product(id, pharmacyId, sku, name, category, rounded, newStock, requiresPrescription, newActive);
    }
}
