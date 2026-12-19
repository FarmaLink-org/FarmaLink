package com.farmalink.workforce.domain.port.in;

import java.math.BigDecimal;
import java.time.Instant;

public record ConsumptionRegisteredEvent(
        String messageId,
        Instant occurredAt,
        String purchaseId,
        String employeeId,
        BigDecimal amount
) {
}