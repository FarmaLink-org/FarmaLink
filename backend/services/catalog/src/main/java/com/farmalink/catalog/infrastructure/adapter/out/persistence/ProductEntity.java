package com.farmalink.catalog.infrastructure.adapter.out.persistence;

import com.farmalink.catalog.domain.model.Product;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;

@Entity
@Table(name = "product")
public class ProductEntity {

    @Id
    @Column(length = 20)
    private String id;

    @Column(name = "pharmacy_id", nullable = false, length = 36)
    private String pharmacyId;

    @Column(nullable = false, length = 20)
    private String sku;

    @Column(nullable = false, length = 160)
    private String name;

    @Column(nullable = false, length = 60)
    private String category;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal price;

    @Column(nullable = false)
    private int stock;

    @Column(name = "requires_prescription", nullable = false)
    private boolean requiresPrescription;

    @Column(nullable = false)
    private boolean active;

    protected ProductEntity() {
    }

    static ProductEntity fromDomain(Product product) {
        ProductEntity entity = new ProductEntity();
        entity.id = product.id();
        entity.pharmacyId = product.pharmacyId();
        entity.sku = product.sku();
        entity.name = product.name();
        entity.category = product.category();
        entity.price = product.price();
        entity.stock = product.stock();
        entity.requiresPrescription = product.requiresPrescription();
        entity.active = product.active();
        return entity;
    }

    Product toDomain() {
        return new Product(id, pharmacyId, sku, name, category, price, stock, requiresPrescription, active);
    }
}
