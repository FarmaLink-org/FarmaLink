package com.farmalink.workforce.infrastructure.adapter.in.web;

import com.farmalink.workforce.domain.model.EmployeeStatus;
import com.farmalink.workforce.domain.model.QuotaCalculation;
import java.math.BigDecimal;
import java.time.LocalDate;

public record QuotaResponse(
        String employeeId,
        String companyId,
        EmployeeStatus status,
        BigDecimal assignedQuota,
        BigDecimal availableQuota,
        LocalDate offboardedAt,
        LocalDate evaluatedOn,
        String ruleApplied
) {
    public static QuotaResponse fromDomain(QuotaCalculation calculation) {
        return new QuotaResponse(
                calculation.employeeId(),
                calculation.companyId(),
                calculation.status(),
                calculation.assignedQuota(),
                calculation.availableQuota(),
                calculation.offboardedAt(),
                calculation.evaluatedOn(),
                calculation.ruleApplied()
        );
    }
}
