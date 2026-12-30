package com.farmalink.workforce.application.service;

import com.farmalink.workforce.domain.model.Employee;
import com.farmalink.workforce.domain.model.EmployeeStatus;
import com.farmalink.workforce.domain.model.PageResult;
import com.farmalink.workforce.domain.port.in.ListEmployeesQuery;
import com.farmalink.workforce.domain.port.out.EmployeeRepositoryPort;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class WorkforceEmployeeListTest {

    @Test
    void shouldNormalizeFiltersAndClampPaging() {
        EmployeeRepositoryPort repositoryPort = mock(EmployeeRepositoryPort.class);
        when(repositoryPort.search(any(), any(), any(), anyInt(), anyInt()))
                .thenReturn(new PageResult<>(List.of(), 0, 100, 0));
        WorkforceEmployeeService service = new WorkforceEmployeeService(repositoryPort);

        service.list(new ListEmployeesQuery(" COMP-01 ", "   ", EmployeeStatus.ACTIVE, -3, 500));

        verify(repositoryPort).search(eq("COMP-01"), isNull(), eq(EmployeeStatus.ACTIVE), eq(0), eq(100));
    }

    @Test
    void shouldUseDefaultPageSizeWhenSizeIsNotPositive() {
        EmployeeRepositoryPort repositoryPort = mock(EmployeeRepositoryPort.class);
        when(repositoryPort.search(any(), any(), any(), anyInt(), anyInt()))
                .thenReturn(new PageResult<>(List.of(), 2, 20, 0));
        WorkforceEmployeeService service = new WorkforceEmployeeService(repositoryPort);

        service.list(new ListEmployeesQuery(null, "ana", null, 2, 0));

        verify(repositoryPort).search(isNull(), eq("ana"), isNull(), eq(2), eq(WorkforceEmployeeService.DEFAULT_PAGE_SIZE));
    }

    @Test
    void shouldReturnThePageProducedByTheRepository() {
        EmployeeRepositoryPort repositoryPort = mock(EmployeeRepositoryPort.class);
        Employee employee = new Employee(
                "EMP-01", "COMP-01", "Ana Perez", "Operaciones", "Analista",
                new BigDecimal("150.00"), EmployeeStatus.ACTIVE, null
        );
        when(repositoryPort.search(any(), any(), any(), anyInt(), anyInt()))
                .thenReturn(new PageResult<>(List.of(employee), 0, 20, 41));
        WorkforceEmployeeService service = new WorkforceEmployeeService(repositoryPort);

        PageResult<Employee> page = service.list(new ListEmployeesQuery("COMP-01", null, null, 0, 20));

        assertEquals(1, page.items().size());
        assertEquals(41, page.totalElements());
        assertEquals(3, page.totalPages());
    }
}
