package com.farmalink.workforce.domain.port.in;

import com.farmalink.workforce.domain.model.Employee;

public interface RegisterEmployeeUseCase {
    Employee register(RegisterEmployeeCommand command);
}
