package com.farmalink.consumption.domain.port.in;

import java.math.BigDecimal;
import java.time.Instant;

public interface RecordConfirmedConsumptionUseCase {
    void recordConfirmed(
            String messageId,
            String purchaseId,
            String employeeId,
            String period,
            BigDecimal amount,
            Instant occurredAt
    );
}