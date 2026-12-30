package com.farmalink.workforce.infrastructure.adapter.in.web;

import com.farmalink.workforce.application.service.EmployeeNotFoundException;
import com.farmalink.workforce.domain.model.Employee;
import com.farmalink.workforce.domain.model.EmployeeStatus;
import com.farmalink.workforce.domain.model.PageResult;
import com.farmalink.workforce.domain.model.QuotaCalculation;
import com.farmalink.workforce.domain.port.in.GetEmployeeQuotaUseCase;
import com.farmalink.workforce.domain.port.in.GetEmployeeUseCase;
import com.farmalink.workforce.domain.port.in.ListEmployeesQuery;
import com.farmalink.workforce.domain.port.in.ListEmployeesUseCase;
import com.farmalink.workforce.domain.port.in.RegisterEmployeeUseCase;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.test.web.servlet.MockMvc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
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

    @MockBean
    private ListEmployeesUseCase listEmployeesUseCase;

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

    private static JwtAuthenticationToken authentication(String role, String organizationId) {
        Jwt jwt = Jwt.withTokenValue("test-token")
                .header("alg", "none")
                .subject("user@farmalink.ec")
                .claim("organizationId", organizationId)
                .claim("roles", List.of(role))
                .build();
        return new JwtAuthenticationToken(jwt, List.of(new SimpleGrantedAuthority("ROLE_" + role)));
    }

    private static Employee sampleEmployee() {
        return new Employee(
                "EMP-100", "COMP-01", "Sofia Navarro", "Sistemas", "Ingeniera",
                new BigDecimal("180.00"), EmployeeStatus.ACTIVE, null
        );
    }

    @Test
    void shouldListEmployeesOfTheCallerCompanyWithPagination() throws Exception {
        when(listEmployeesUseCase.list(any()))
                .thenReturn(new PageResult<>(List.of(sampleEmployee()), 1, 10, 11));

        mockMvc.perform(get("/api/v1/workforce/employees")
                        .param("page", "1")
                        .param("size", "10")
                        .param("q", "sofia")
                        .param("status", "ACTIVE")
                        .principal(authentication("COMPANY", "COMP-01")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value("EMP-100"))
                .andExpect(jsonPath("$.page").value(1))
                .andExpect(jsonPath("$.size").value(10))
                .andExpect(jsonPath("$.totalElements").value(11))
                .andExpect(jsonPath("$.totalPages").value(2));

        ArgumentCaptor<ListEmployeesQuery> captor = ArgumentCaptor.forClass(ListEmployeesQuery.class);
        verify(listEmployeesUseCase).list(captor.capture());
        assertEquals("COMP-01", captor.getValue().companyId());
        assertEquals("sofia", captor.getValue().query());
        assertEquals(EmployeeStatus.ACTIVE, captor.getValue().status());
        assertEquals(1, captor.getValue().page());
        assertEquals(10, captor.getValue().size());
    }

    @Test
    void shouldRejectCompanyUserAskingForAnotherCompany() throws Exception {
        mockMvc.perform(get("/api/v1/workforce/employees")
                        .param("companyId", "COMP-OTHER")
                        .principal(authentication("COMPANY", "COMP-01")))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));

        verify(listEmployeesUseCase, never()).list(any());
    }

    @Test
    void shouldLetAdminFilterByAnyCompany() throws Exception {
        when(listEmployeesUseCase.list(any())).thenReturn(new PageResult<>(List.of(), 0, 20, 0));

        mockMvc.perform(get("/api/v1/workforce/employees")
                        .param("companyId", "COMP-OTHER")
                        .principal(authentication("ADMIN", "ORG-ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isEmpty());

        ArgumentCaptor<ListEmployeesQuery> captor = ArgumentCaptor.forClass(ListEmployeesQuery.class);
        verify(listEmployeesUseCase).list(captor.capture());
        assertEquals("COMP-OTHER", captor.getValue().companyId());
    }

    @Test
    void shouldRejectListWithoutAuthentication() throws Exception {
        mockMvc.perform(get("/api/v1/workforce/employees"))
                .andExpect(status().isForbidden());
    }

    @Test
    void shouldReturnBadRequestForUnknownStatusFilter() throws Exception {
        mockMvc.perform(get("/api/v1/workforce/employees")
                        .param("status", "NOT_A_STATUS")
                        .principal(authentication("ADMIN", "ORG-ADMIN")))
                .andExpect(status().isBadRequest());
    }
}
