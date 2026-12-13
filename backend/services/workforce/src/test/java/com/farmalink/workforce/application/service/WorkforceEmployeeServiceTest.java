package com.farmalink.workforce.application.service;

import com.farmalink.workforce.domain.model.Employee;
import com.farmalink.workforce.domain.model.EmployeeStatus;
import com.farmalink.workforce.domain.model.QuotaCalculation;
import com.farmalink.workforce.domain.port.in.RegisterEmployeeCommand;
import com.farmalink.workforce.domain.port.out.EmployeeRepositoryPort;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class WorkforceEmployeeServiceTest {

    @Test
    void shouldRegisterActiveEmployeeWithDefaultStatus() {
        EmployeeRepositoryPort repositoryPort = mock(EmployeeRepositoryPort.class);
        when(repositoryPort.existsById("EMP-01")).thenReturn(false);
        when(repositoryPort.save(any(Employee.class))).thenAnswer(invocation -> invocation.getArgument(0));

        WorkforceEmployeeService service = new WorkforceEmployeeService(repositoryPort);
        RegisterEmployeeCommand command = new RegisterEmployeeCommand(
                "EMP-01",
                "COMP-01",
                "Ana Perez",
                "Operaciones",
                "Analista",
                new BigDecimal("150.00"),
                null,
                null
        );

        Employee created = service.register(command);

        assertEquals("EMP-01", created.getId());
        assertEquals(EmployeeStatus.ACTIVE, created.getStatus());
        assertEquals(new BigDecimal("150.00"), created.getQuota());
        verify(repositoryPort).save(any(Employee.class));
    }

    @Test
    void shouldThrowDuplicateExceptionWhenEmployeeAlreadyExists() {
        EmployeeRepositoryPort repositoryPort = mock(EmployeeRepositoryPort.class);
        when(repositoryPort.existsById("EMP-01")).thenReturn(true);

        WorkforceEmployeeService service = new WorkforceEmployeeService(repositoryPort);
        RegisterEmployeeCommand command = new RegisterEmployeeCommand(
                "EMP-01",
                "COMP-01",
                "Ana Perez",
                "Operaciones",
                "Analista",
                new BigDecimal("100.00"),
                EmployeeStatus.ACTIVE,
                null
        );

        assertThrows(DuplicateEmployeeException.class, () -> service.register(command));
    }

    @Test
    void shouldThrowNotFoundWhenEmployeeDoesNotExist() {
        EmployeeRepositoryPort repositoryPort = mock(EmployeeRepositoryPort.class);
        when(repositoryPort.findById("EMP-999")).thenReturn(Optional.empty());

        WorkforceEmployeeService service = new WorkforceEmployeeService(repositoryPort);

        assertThrows(EmployeeNotFoundException.class, () -> service.getById("EMP-999"));
    }

    @Test
    void shouldCalculateQuotaRulesAcrossEmployeeStatuses() {
        LocalDate offboardDate = LocalDate.of(2026, 12, 10);

        Employee active = new Employee(
                "EMP-ACT", "COMP-01", "Luis Luna", "IT", "Dev",
                new BigDecimal("200.00"), EmployeeStatus.ACTIVE, null
        );
        QuotaCalculation activeCalc = active.calculateQuota(LocalDate.of(2026, 12, 15));
        assertEquals(new BigDecimal("200.00"), activeCalc.availableQuota());
        assertEquals("ACTIVE_FULL_QUOTA", activeCalc.ruleApplied());

        Employee pendingBefore = new Employee(
                "EMP-PEN-1", "COMP-01", "Mili Rios", "RRHH", "Lead",
                new BigDecimal("200.00"), EmployeeStatus.OFFBOARDED_PENDING, offboardDate
        );
        QuotaCalculation beforeCalc = pendingBefore.calculateQuota(LocalDate.of(2026, 12, 5));
        assertEquals(new BigDecimal("200.00"), beforeCalc.availableQuota());
        assertEquals("OFFBOARDED_PENDING_BEFORE_DATE_FULL_QUOTA", beforeCalc.ruleApplied());

        Employee pendingEffective = new Employee(
                "EMP-PEN-2", "COMP-01", "Cris Paz", "Finanzas", "Analyst",
                new BigDecimal("200.00"), EmployeeStatus.OFFBOARDED_PENDING, offboardDate
        );
        QuotaCalculation effectiveCalc = pendingEffective.calculateQuota(LocalDate.of(2026, 12, 10));
        assertEquals(new BigDecimal("100.00"), effectiveCalc.availableQuota());
        assertEquals("OFFBOARDED_PENDING_HALF_QUOTA", effectiveCalc.ruleApplied());

        Employee settled = new Employee(
                "EMP-SET", "COMP-01", "Dani Vera", "Logistica", "Coord",
                new BigDecimal("200.00"), EmployeeStatus.OFFBOARDED_SETTLED, offboardDate
        );
        QuotaCalculation settledCalc = settled.calculateQuota(LocalDate.of(2026, 12, 15));
        assertEquals(new BigDecimal("0.00"), settledCalc.availableQuota());
        assertEquals("OFFBOARDED_SETTLED_ZERO_QUOTA", settledCalc.ruleApplied());
    }
}