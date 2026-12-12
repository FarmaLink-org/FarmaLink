package com.farmalink.consumption.domain.port.in;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record RegisterPurchaseCommand(
        String id,
        String companyId,
        String pharmacyId,
        String branchId,
        String employeeId,
        BigDecimal total,
        Instant occurredAt,
        String period,
        String registeredBy,
        List<RegisterPurchaseItemCommand> items
) {
}
