package com.farmalink.workforce.domain.port.in;

import com.farmalink.workforce.domain.model.Employee;

public interface GetEmployeeUseCase {
    Employee getById(String employeeId);
}
