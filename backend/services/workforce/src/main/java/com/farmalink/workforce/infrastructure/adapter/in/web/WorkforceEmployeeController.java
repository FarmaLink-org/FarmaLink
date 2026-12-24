package com.farmalink.workforce.infrastructure.adapter.in.web;

import com.farmalink.workforce.domain.model.Employee;
import com.farmalink.workforce.domain.model.EmployeeStatus;
import com.farmalink.workforce.domain.model.PageResult;
import com.farmalink.workforce.domain.model.QuotaCalculation;
import com.farmalink.workforce.domain.port.in.GetEmployeeQuotaUseCase;
import com.farmalink.workforce.domain.port.in.GetEmployeeUseCase;
import com.farmalink.workforce.domain.port.in.ListEmployeesQuery;
import com.farmalink.workforce.domain.port.in.ListEmployeesUseCase;
import com.farmalink.workforce.domain.port.in.RegisterEmployeeCommand;
import com.farmalink.workforce.domain.port.in.RegisterEmployeeUseCase;
import jakarta.validation.Valid;
import java.net.URI;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/workforce/employees")
public class WorkforceEmployeeController {

    private final RegisterEmployeeUseCase registerEmployeeUseCase;
    private final GetEmployeeUseCase getEmployeeUseCase;
    private final GetEmployeeQuotaUseCase getEmployeeQuotaUseCase;
    private final ListEmployeesUseCase listEmployeesUseCase;

    public WorkforceEmployeeController(
            RegisterEmployeeUseCase registerEmployeeUseCase,
            GetEmployeeUseCase getEmployeeUseCase,
            GetEmployeeQuotaUseCase getEmployeeQuotaUseCase,
            ListEmployeesUseCase listEmployeesUseCase
    ) {
        this.registerEmployeeUseCase = registerEmployeeUseCase;
        this.getEmployeeUseCase = getEmployeeUseCase;
        this.getEmployeeQuotaUseCase = getEmployeeQuotaUseCase;
        this.listEmployeesUseCase = listEmployeesUseCase;
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN','COMPANY')")
    public ResponseEntity<EmployeeResponse> createEmployee(@Valid @RequestBody CreateEmployeeRequest request) {
        RegisterEmployeeCommand command = new RegisterEmployeeCommand(
                request.id(),
                request.companyId(),
                request.name(),
                request.department(),
                request.position(),
                request.quota(),
                request.status(),
                request.offboardedAt()
        );
        Employee created = registerEmployeeUseCase.register(command);
        return ResponseEntity
                .created(URI.create("/api/v1/workforce/employees/" + created.getId()))
                .body(EmployeeResponse.fromDomain(created));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN','COMPANY','PHARMACY')")
    public ResponseEntity<PageResponse<EmployeeResponse>> listEmployees(
            @RequestParam(required = false) String companyId,
            @RequestParam(name = "q", required = false) String query,
            @RequestParam(required = false) EmployeeStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            Authentication authentication
    ) {
        String effectiveCompanyId = CallerScope.from(authentication).companyFilter(companyId);
        PageResult<Employee> result = listEmployeesUseCase.list(
                new ListEmployeesQuery(effectiveCompanyId, query, status, page, size)
        );
        return ResponseEntity.ok(PageResponse.from(result, EmployeeResponse::fromDomain));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','COMPANY','PHARMACY')")
    public ResponseEntity<EmployeeResponse> getEmployeeById(@PathVariable String id) {
        Employee employee = getEmployeeUseCase.getById(id);
        return ResponseEntity.ok(EmployeeResponse.fromDomain(employee));
    }

    @GetMapping("/{id}/quota")
    @PreAuthorize("hasAnyRole('ADMIN','COMPANY','PHARMACY')")
    public ResponseEntity<QuotaResponse> getEmployeeQuota(@PathVariable String id) {
        QuotaCalculation calculation = getEmployeeQuotaUseCase.getQuotaByEmployeeId(id);
        return ResponseEntity.ok(QuotaResponse.fromDomain(calculation));
    }
}