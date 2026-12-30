package com.farmalink.workforce.domain.port.in;

import com.farmalink.workforce.domain.model.Employee;
import com.farmalink.workforce.domain.model.PageResult;

public interface ListEmployeesUseCase {
    PageResult<Employee> list(ListEmployeesQuery query);
}
