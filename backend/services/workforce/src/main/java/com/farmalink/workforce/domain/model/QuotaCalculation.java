package com.farmalink.workforce.domain.model;

import java.math.BigDecimal;
import java.time.LocalDate;

public record QuotaCalculation(
        String employeeId,
        String companyId,
        EmployeeStatus status,
        BigDecimal assignedQuota,
        BigDecimal availableQuota,
        LocalDate offboardedAt,
        LocalDate evaluatedOn,
        String ruleApplied
) {
}
