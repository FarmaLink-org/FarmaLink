package com.farmalink.workforce.infrastructure.adapter.in.web;

import com.farmalink.workforce.domain.model.EmployeeStatus;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;

public record CreateEmployeeRequest(
        @Size(max = 20) String id,
        @NotBlank @Size(max = 20) String companyId,
        @NotBlank @Size(max = 140) String name,
        @NotBlank @Size(max = 80) String department,
        @Size(max = 100) String position,
        @NotNull @DecimalMin(value = "0.00", inclusive = true) BigDecimal quota,
        EmployeeStatus status,
        LocalDate offboardedAt
) {
}
