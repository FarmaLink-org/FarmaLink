package com.farmalink.consumption.domain.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;

public class ConsumptionSummary {

    private final Long id;
    private final String employeeId;
    private final String period;
    private BigDecimal confirmedTotal;
    private Instant updatedAt;

    public ConsumptionSummary(
            Long id,
            String employeeId,
            String period,
            BigDecimal confirmedTotal,
            Instant updatedAt
    ) {
        this.id = id;
        this.employeeId = Objects.requireNonNull(employeeId, "employeeId is required");
        this.period = Objects.requireNonNull(period, "period is required");
        this.confirmedTotal = confirmedTotal != null ? confirmedTotal : BigDecimal.ZERO;
        this.updatedAt = updatedAt != null ? updatedAt : Instant.now();
    }

    public void addConfirmedAmount(BigDecimal amount, Instant at) {
        BigDecimal delta = amount != null ? amount : BigDecimal.ZERO;
        if (delta.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Confirmed amount delta cannot be negative");
        }
        this.confirmedTotal = this.confirmedTotal.add(delta);
        this.updatedAt = at != null ? at : Instant.now();
    }

    public Long getId() { return id; }
    public String getEmployeeId() { return employeeId; }
    public String getPeriod() { return period; }
    public BigDecimal getConfirmedTotal() { return confirmedTotal; }
    public Instant getUpdatedAt() { return updatedAt; }
}