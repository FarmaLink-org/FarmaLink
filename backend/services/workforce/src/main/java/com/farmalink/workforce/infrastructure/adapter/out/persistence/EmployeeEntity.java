package com.farmalink.workforce.infrastructure.adapter.out.persistence;

import com.farmalink.workforce.domain.model.Employee;
import com.farmalink.workforce.domain.model.EmployeeStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "employee")
public class EmployeeEntity {

    @Id
    @Column(name = "id", length = 20, nullable = false)
    private String id;

    @Column(name = "company_id", length = 36, nullable = false)
    private String companyId;

    @Column(name = "name", length = 140, nullable = false)
    private String name;

    @Column(name = "department", length = 80, nullable = false)
    private String department;

    @Column(name = "position", length = 100)
    private String position;

    @Column(name = "quota", precision = 10, scale = 2, nullable = false)
    private BigDecimal quota;

    @Column(name = "reserved_quota", precision = 10, scale = 2, nullable = false)
    private BigDecimal reservedQuota;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", length = 24, nullable = false)
    private EmployeeStatus status;

    @Column(name = "offboarded_at")
    private LocalDate offboardedAt;

    protected EmployeeEntity() {
    }

    public EmployeeEntity(
            String id,
            String companyId,
            String name,
            String department,
            String position,
            BigDecimal quota,
            BigDecimal reservedQuota,
            EmployeeStatus status,
            LocalDate offboardedAt
    ) {
        this.id = id;
        this.companyId = companyId;
        this.name = name;
        this.department = department;
        this.position = position;
        this.quota = quota;
        this.reservedQuota = reservedQuota != null ? reservedQuota : BigDecimal.ZERO;
        this.status = status;
        this.offboardedAt = offboardedAt;
    }

    public static EmployeeEntity fromDomain(Employee employee) {
        return new EmployeeEntity(
                employee.getId(),
                employee.getCompanyId(),
                employee.getName(),
                employee.getDepartment(),
                employee.getPosition(),
                employee.getQuota(),
                employee.getReservedQuota(),
                employee.getStatus(),
                employee.getOffboardedAt()
        );
    }

    public Employee toDomain() {
        return new Employee(
                this.id,
                this.companyId,
                this.name,
                this.department,
                this.position,
                this.quota,
                this.reservedQuota,
                this.status,
                this.offboardedAt
        );
    }
}