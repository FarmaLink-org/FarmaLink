package com.farmalink.consumption.infrastructure.adapter.out.persistence;

import com.farmalink.consumption.domain.model.PurchaseItem;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;

@Entity
@Table(name = "consumption_item")
public class ConsumptionItemEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "consumption_id", nullable = false)
    private ConsumptionEntity consumption;

    @Column(name = "product_id", length = 20, nullable = false)
    private String productId;

    @Column(name = "name", length = 160, nullable = false)
    private String name;

    @Column(name = "category", length = 60, nullable = false)
    private String category;

    @Column(name = "qty", nullable = false)
    private Integer qty;

    @Column(name = "unit_price", precision = 10, scale = 2, nullable = false)
    private BigDecimal unitPrice;

    protected ConsumptionItemEntity() {
    }

    public ConsumptionItemEntity(
            Long id,
            ConsumptionEntity consumption,
            String productId,
            String name,
            String category,
            Integer qty,
            BigDecimal unitPrice
    ) {
        this.id = id;
        this.consumption = consumption;
        this.productId = productId;
        this.name = name;
        this.category = category;
        this.qty = qty;
        this.unitPrice = unitPrice;
    }

    public static ConsumptionItemEntity fromDomain(PurchaseItem item, ConsumptionEntity parent) {
        return new ConsumptionItemEntity(
                item.getId(),
                parent,
                item.getProductId(),
                item.getName(),
                item.getCategory(),
                item.getQty(),
                item.getUnitPrice()
        );
    }

    public PurchaseItem toDomain() {
        return new PurchaseItem(
                this.id,
                this.productId,
                this.name,
                this.category,
                this.qty,
                this.unitPrice
        );
    }

    public void setConsumption(ConsumptionEntity consumption) {
        this.consumption = consumption;
    }
}
