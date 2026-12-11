package com.farmalink.workforce.infrastructure.adapter.out.persistence;

import com.farmalink.workforce.domain.model.Employee;
import com.farmalink.workforce.domain.port.out.EmployeeRepositoryPort;
import java.util.Optional;

public class EmployeePersistenceAdapter implements EmployeeRepositoryPort {

    private final SpringDataEmployeeRepository repository;

    public EmployeePersistenceAdapter(SpringDataEmployeeRepository repository) {
        this.repository = repository;
    }

    @Override
    public boolean existsById(String id) {
        return repository.existsById(id);
    }

    @Override
    public Employee save(Employee employee) {
        return repository.save(EmployeeEntity.fromDomain(employee)).toDomain();
    }

    @Override
    public Optional<Employee> findById(String id) {
        return repository.findById(id).map(EmployeeEntity::toDomain);
    }
}
