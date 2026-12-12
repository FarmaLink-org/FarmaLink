package com.farmalink.workforce.infrastructure.adapter.in.web;

import com.farmalink.workforce.domain.model.Employee;
import com.farmalink.workforce.domain.model.EmployeeStatus;
import java.math.BigDecimal;
import java.time.LocalDate;

public record EmployeeResponse(
        String id,
        String companyId,
        String name,
        String department,
        String position,
        BigDecimal quota,
        EmployeeStatus status,
        LocalDate offboardedAt
) {
    public static EmployeeResponse fromDomain(Employee employee) {
        return new EmployeeResponse(
                employee.getId(),
                employee.getCompanyId(),
                employee.getName(),
                employee.getDepartment(),
                employee.getPosition(),
                employee.getQuota(),
                employee.getStatus(),
                employee.getOffboardedAt()
        );
    }
}
