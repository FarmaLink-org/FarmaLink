package com.farmalink.workforce.domain.port.in;

import com.farmalink.workforce.domain.model.EmployeeStatus;
import java.math.BigDecimal;
import java.time.LocalDate;

public record RegisterEmployeeCommand(
        String id,
        String companyId,
        String name,
        String department,
        String position,
        BigDecimal quota,
        EmployeeStatus status,
        LocalDate offboardedAt
) {
}
