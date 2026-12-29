package com.farmalink.workforce.domain.port.out;

import com.farmalink.workforce.domain.model.Employee;
import com.farmalink.workforce.domain.model.EmployeeStatus;
import com.farmalink.workforce.domain.model.PageResult;
import java.util.Optional;

public interface EmployeeRepositoryPort {
    boolean existsById(String id);
    Employee save(Employee employee);
    Optional<Employee> findById(String id);
    PageResult<Employee> search(String companyId, String query, EmployeeStatus status, int page, int size);
}
