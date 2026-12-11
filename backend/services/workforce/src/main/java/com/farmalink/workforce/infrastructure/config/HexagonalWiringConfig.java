package com.farmalink.workforce.infrastructure.config;

import com.farmalink.workforce.application.service.WorkforceEmployeeService;
import com.farmalink.workforce.domain.port.out.EmployeeRepositoryPort;
import com.farmalink.workforce.infrastructure.adapter.out.persistence.EmployeePersistenceAdapter;
import com.farmalink.workforce.infrastructure.adapter.out.persistence.SpringDataEmployeeRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class HexagonalWiringConfig {

    @Bean
    public EmployeeRepositoryPort employeeRepositoryPort(SpringDataEmployeeRepository repository) {
        return new EmployeePersistenceAdapter(repository);
    }

    @Bean
    public WorkforceEmployeeService workforceEmployeeService(EmployeeRepositoryPort employeeRepositoryPort) {
        return new WorkforceEmployeeService(employeeRepositoryPort);
    }
}
