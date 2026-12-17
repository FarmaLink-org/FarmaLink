package com.farmalink.workforce.domain.port.in;

import com.farmalink.workforce.domain.model.QuotaCalculation;

public interface GetEmployeeQuotaUseCase {
    QuotaCalculation getQuotaByEmployeeId(String employeeId);
}
