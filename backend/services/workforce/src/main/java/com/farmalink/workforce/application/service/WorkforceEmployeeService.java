package com.farmalink.workforce.application.service;

import com.farmalink.workforce.domain.model.Employee;
import com.farmalink.workforce.domain.model.EmployeeStatus;
import com.farmalink.workforce.domain.model.QuotaCalculation;
import com.farmalink.workforce.domain.port.in.GetEmployeeQuotaUseCase;
import com.farmalink.workforce.domain.port.in.GetEmployeeUseCase;
import com.farmalink.workforce.domain.port.in.RegisterEmployeeCommand;
import com.farmalink.workforce.domain.port.in.RegisterEmployeeUseCase;
import com.farmalink.workforce.domain.port.out.EmployeeRepositoryPort;
import java.time.LocalDate;
import java.util.Objects;

public class WorkforceEmployeeService implements
        RegisterEmployeeUseCase,
        GetEmployeeUseCase,
        GetEmployeeQuotaUseCase {

    private final EmployeeRepositoryPort employeeRepositoryPort;

    public WorkforceEmployeeService(EmployeeRepositoryPort employeeRepositoryPort) {
        this.employeeRepositoryPort = Objects.requireNonNull(
                employeeRepositoryPort,
                "employeeRepositoryPort is required"
        );
    }

    @Override
    public Employee register(RegisterEmployeeCommand command) {
        Objects.requireNonNull(command, "command is required");
        String normalizedId = command.id() != null ? command.id().trim() : null;
        if (normalizedId != null && !normalizedId.isEmpty() && employeeRepositoryPort.existsById(normalizedId)) {
            throw new DuplicateEmployeeException(normalizedId);
        }

        EmployeeStatus resolvedStatus = command.status() != null ? command.status() : EmployeeStatus.ACTIVE;
        Employee employee = new Employee(
                normalizedId,
                command.companyId(),
                command.name(),
                command.department(),
                command.position(),
                command.quota(),
                resolvedStatus,
                command.offboardedAt()
        );
        return employeeRepositoryPort.save(employee);
    }

    @Override
    public Employee getById(String employeeId) {
        return employeeRepositoryPort.findById(employeeId)
                .orElseThrow(() -> new EmployeeNotFoundException(employeeId));
    }

    @Override
    public QuotaCalculation getQuotaByEmployeeId(String employeeId) {
        Employee employee = getById(employeeId);
        return employee.calculateQuota(LocalDate.now());
    }
}
