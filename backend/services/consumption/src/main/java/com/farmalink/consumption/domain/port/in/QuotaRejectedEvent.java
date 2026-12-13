package com.farmalink.consumption.domain.port.in;

import java.math.BigDecimal;
import java.time.Instant;

public record QuotaRejectedEvent(
        String messageId,
        Instant occurredAt,
        String purchaseId,
        String employeeId,
        BigDecimal amount,
        String reason
) {
}