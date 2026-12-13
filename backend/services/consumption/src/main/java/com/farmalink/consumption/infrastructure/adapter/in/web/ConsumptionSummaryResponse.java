package com.farmalink.consumption.infrastructure.adapter.in.web;

import com.farmalink.consumption.domain.model.ConsumptionSummary;
import java.math.BigDecimal;
import java.time.Instant;

public record ConsumptionSummaryResponse(
        String employeeId,
        String period,
        BigDecimal confirmedTotal,
        Instant updatedAt
) {
    public static ConsumptionSummaryResponse fromDomain(ConsumptionSummary summary) {
        return new ConsumptionSummaryResponse(
                summary.getEmployeeId(),
                summary.getPeriod(),
                summary.getConfirmedTotal(),
                summary.getUpdatedAt()
        );
    }
}