package com.farmalink.workforce.infrastructure.adapter.in.web;

import com.farmalink.workforce.application.service.EmployeeNotFoundException;
import com.farmalink.workforce.domain.model.Employee;
import com.farmalink.workforce.domain.model.EmployeeStatus;
import com.farmalink.workforce.domain.model.QuotaCalculation;
import com.farmalink.workforce.domain.port.in.GetEmployeeQuotaUseCase;
import com.farmalink.workforce.domain.port.in.GetEmployeeUseCase;
import com.farmalink.workforce.domain.port.in.RegisterEmployeeUseCase;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(WorkforceEmployeeController.class)
@AutoConfigureMockMvc(addFilters = false)
class WorkforceEmployeeControllerFunctionalTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private RegisterEmployeeUseCase registerEmployeeUseCase;

    @MockBean
    private GetEmployeeUseCase getEmployeeUseCase;

    @MockBean
    private GetEmployeeQuotaUseCase getEmployeeQuotaUseCase;

    @Test
    void shouldCreateEmployeeAndReturnCreated() throws Exception {
        Employee created = new Employee(
                "EMP-100",
                "COMP-01",
                "Sofia Navarro",
                "Sistemas",
                "Ingeniera",
                new BigDecimal("180.00"),
                EmployeeStatus.ACTIVE,
                null
        );
        when(registerEmployeeUseCase.register(any())).thenReturn(created);

        mockMvc.perform(post("/api/v1/workforce/employees")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "id": "EMP-100",
                                  "companyId": "COMP-01",
                                  "name": "Sofia Navarro",
                                  "department": "Sistemas",
                                  "position": "Ingeniera",
                                  "quota": 180.00,
                                  "status": "ACTIVE"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/v1/workforce/employees/EMP-100"))
                .andExpect(jsonPath("$.id").value("EMP-100"))
                .andExpect(jsonPath("$.status").value("ACTIVE"));
    }

    @Test
    void shouldReturnEmployeeById() throws Exception {
        Employee employee = new Employee(
                "EMP-100",
                "COMP-01",
                "Sofia Navarro",
                "Sistemas",
                "Ingeniera",
                new BigDecimal("180.00"),
                EmployeeStatus.ACTIVE,
                null
        );
        when(getEmployeeUseCase.getById("EMP-100")).thenReturn(employee);

        mockMvc.perform(get("/api/v1/workforce/employees/EMP-100"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Sofia Navarro"));
    }

    @Test
    void shouldReturnQuotaCalculationForEmployee() throws Exception {
        QuotaCalculation calculation = new QuotaCalculation(
                "EMP-100",
                "COMP-01",
                EmployeeStatus.ACTIVE,
                new BigDecimal("180.00"),
                new BigDecimal("180.00"),
                null,
                LocalDate.of(2026, 12, 12),
                "ACTIVE_FULL_QUOTA"
        );
        when(getEmployeeQuotaUseCase.getQuotaByEmployeeId("EMP-100")).thenReturn(calculation);

        mockMvc.perform(get("/api/v1/workforce/employees/EMP-100/quota"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.availableQuota").value(180.00))
                .andExpect(jsonPath("$.ruleApplied").value("ACTIVE_FULL_QUOTA"));
    }

    @Test
    void shouldReturnNotFoundWhenEmployeeDoesNotExist() throws Exception {
        when(getEmployeeUseCase.getById("EMP-MISSING"))
                .thenThrow(new EmployeeNotFoundException("EMP-MISSING"));

        mockMvc.perform(get("/api/v1/workforce/employees/EMP-MISSING"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("EMPLOYEE_NOT_FOUND"));
    }
}