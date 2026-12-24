package com.farmalink.consumption.infrastructure.adapter.out.persistence;

import com.farmalink.consumption.domain.model.Purchase;
import com.farmalink.consumption.domain.model.PurchaseItem;
import com.farmalink.consumption.domain.model.PurchaseStatus;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "consumption")
public class ConsumptionEntity {

    /** Valor de void_reason que marca una compra PENDING (el esquema no tiene ese estado). */
    public static final String PENDING_MARKER = "STATUS:PENDING";

    @Id
    @Column(name = "id", length = 20, nullable = false)
    private String id;

    @Column(name = "company_id", length = 36, nullable = false)
    private String companyId;

    @Column(name = "pharmacy_id", length = 36, nullable = false)
    private String pharmacyId;

    @Column(name = "branch_id", length = 20, nullable = false)
    private String branchId;

    @Column(name = "employee_id", length = 20, nullable = false)
    private String employeeId;

    @Column(name = "total", precision = 10, scale = 2, nullable = false)
    private BigDecimal total;

    @Column(name = "occurred_at", nullable = false)
    private Instant occurredAt;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "period", columnDefinition = "char(7)", length = 7, nullable = false)
    private String period;

    @Column(name = "status", length = 10, nullable = false)
    private String status;

    @Column(name = "registered_by", length = 120)
    private String registeredBy;

    @Column(name = "void_reason", columnDefinition = "TEXT")
    private String voidReason;

    @OneToMany(mappedBy = "consumption", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    private List<ConsumptionItemEntity> items = new ArrayList<>();

    protected ConsumptionEntity() {
    }

    public ConsumptionEntity(
            String id,
            String companyId,
            String pharmacyId,
            String branchId,
            String employeeId,
            BigDecimal total,
            Instant occurredAt,
            String period,
            String status,
            String registeredBy,
            String voidReason
    ) {
        this.id = id;
        this.companyId = companyId;
        this.pharmacyId = pharmacyId;
        this.branchId = branchId;
        this.employeeId = employeeId;
        this.total = total;
        this.occurredAt = occurredAt;
        this.period = period;
        this.status = status;
        this.registeredBy = registeredBy;
        this.voidReason = voidReason;
    }

    public static ConsumptionEntity fromDomain(Purchase purchase) {
        String dbStatus = switch (purchase.getStatus()) {
            case PENDING, CONFIRMED -> "VALIDATED";
            case REJECTED -> "VOIDED";
        };
        String reason = purchase.getVoidReason();
        if (reason == null && purchase.getStatus() == PurchaseStatus.PENDING) {
            reason = PENDING_MARKER;
        }
        ConsumptionEntity entity = new ConsumptionEntity(
                purchase.getId(),
                purchase.getCompanyId(),
                purchase.getPharmacyId(),
                purchase.getBranchId(),
                purchase.getEmployeeId(),
                purchase.getTotal(),
                purchase.getOccurredAt(),
                purchase.getPeriod(),
                dbStatus,
                purchase.getRegisteredBy(),
                reason
        );
        for (PurchaseItem item : purchase.getItems()) {
            ConsumptionItemEntity itemEntity = ConsumptionItemEntity.fromDomain(item, entity);
            entity.items.add(itemEntity);
        }
        return entity;
    }

    public Purchase toDomain() {
        PurchaseStatus resolvedStatus;
        if ("VOIDED".equalsIgnoreCase(this.status)) {
            resolvedStatus = PurchaseStatus.REJECTED;
        } else if (PENDING_MARKER.equals(this.voidReason)) {
            resolvedStatus = PurchaseStatus.PENDING;
        } else {
            resolvedStatus = PurchaseStatus.CONFIRMED;
        }
        String cleanReason = PENDING_MARKER.equals(this.voidReason) ? null : this.voidReason;
        String normalizedPeriod = this.period != null ? this.period.trim() : null;
        List<PurchaseItem> domainItems = this.items.stream()
                .map(ConsumptionItemEntity::toDomain)
                .toList();
        return new Purchase(
                this.id,
                this.companyId,
                this.pharmacyId,
                this.branchId,
                this.employeeId,
                this.total,
                this.occurredAt,
                normalizedPeriod,
                resolvedStatus,
                this.registeredBy,
                cleanReason,
                domainItems
        );
    }
}

