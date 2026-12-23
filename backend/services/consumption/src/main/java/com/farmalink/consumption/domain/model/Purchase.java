package com.farmalink.consumption.domain.model;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Objects;

public class Purchase {

    private static final DateTimeFormatter PERIOD_FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM").withZone(ZoneOffset.UTC);

    private final String id;
    private final String companyId;
    private final String pharmacyId;
    private final String branchId;
    private final String employeeId;
    private final BigDecimal total;
    private final Instant occurredAt;
    private final String period;
    private PurchaseStatus status;
    private final String registeredBy;
    private String voidReason;
    private final List<PurchaseItem> items;

    public Purchase(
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
            List<PurchaseItem> items
    ) {
        this.id = requireNonBlank(id, "id is required");
        this.companyId = requireNonBlank(companyId, "companyId is required");
        this.pharmacyId = requireNonBlank(pharmacyId, "pharmacyId is required");
        this.branchId = requireNonBlank(branchId, "branchId is required");
        this.employeeId = requireNonBlank(employeeId, "employeeId is required");
        if (items == null || items.isEmpty()) {
            throw new IllegalArgumentException("items must not be empty");
        }
        this.items = List.copyOf(items);
        this.occurredAt = occurredAt != null ? occurredAt : Instant.now();
        this.period = (period != null && !period.isBlank())
                ? period.trim()
                : PERIOD_FORMATTER.format(this.occurredAt);

        BigDecimal computedTotal = this.items.stream()
                .map(PurchaseItem::lineTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);
        BigDecimal resolvedTotal = (total != null)
                ? total.setScale(2, RoundingMode.HALF_UP)
                : computedTotal;
        if (resolvedTotal.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("total must be greater than 0");
        }
        this.total = resolvedTotal;
        this.status = Objects.requireNonNullElse(status, PurchaseStatus.PENDING);
        this.registeredBy = (registeredBy != null && !registeredBy.isBlank()) ? registeredBy.trim() : null;
        this.voidReason = (voidReason != null && !voidReason.isBlank()) ? voidReason.trim() : null;
    }

    public void confirm() {
        if (this.status == PurchaseStatus.CONFIRMED) {
            return;
        }
        if (this.status != PurchaseStatus.PENDING) {
            throw new IllegalStateException("Only PENDING purchases can be confirmed");
        }
        this.status = PurchaseStatus.CONFIRMED;
        this.voidReason = null;
    }

    public void reject(String reason) {
        if (this.status == PurchaseStatus.REJECTED) {
            return;
        }
        if (this.status != PurchaseStatus.PENDING) {
            throw new IllegalStateException("Only PENDING purchases can be rejected");
        }
        this.status = PurchaseStatus.REJECTED;
        this.voidReason = (reason != null && !reason.isBlank()) ? reason.trim() : "REJECTED";
    }

    public String getId() {
        return id;
    }

    public String getCompanyId() {
        return companyId;
    }

    public String getPharmacyId() {
        return pharmacyId;
    }

    public String getBranchId() {
        return branchId;
    }

    public String getEmployeeId() {
        return employeeId;
    }

    public BigDecimal getTotal() {
        return total;
    }

    public Instant getOccurredAt() {
        return occurredAt;
    }

    public String getPeriod() {
        return period;
    }

    public PurchaseStatus getStatus() {
        return status;
    }

    public String getRegisteredBy() {
        return registeredBy;
    }

    public String getVoidReason() {
        return voidReason;
    }

    public List<PurchaseItem> getItems() {
        return items;
    }

    private static String requireNonBlank(String value, String message) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(message);
        }
        return value.trim();
    }
}