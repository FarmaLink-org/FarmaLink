package com.farmalink.consumption.infrastructure.adapter.out.persistence;

import com.farmalink.consumption.domain.model.ConsumptionSummary;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.math.BigDecimal;
import java.time.Instant;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(
        name = "consumption_summary",
        uniqueConstraints = @UniqueConstraint(
                name = "uq_consumption_summary_employee_period",
                columnNames = {"employee_id", "period"}
        )
)
public class ConsumptionSummaryEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @Column(name = "employee_id", length = 20, nullable = false)
    private String employeeId;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "period", columnDefinition = "char(7)", length = 7, nullable = false)
    private String period;

    @Column(name = "confirmed_total", precision = 12, scale = 2, nullable = false)
    private BigDecimal confirmedTotal;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected ConsumptionSummaryEntity() {}

    public ConsumptionSummaryEntity(
            Long id,
            String employeeId,
            String period,
            BigDecimal confirmedTotal,
            Instant updatedAt
    ) {
        this.id = id;
        this.employeeId = employeeId;
        this.period = period;
        this.confirmedTotal = confirmedTotal;
        this.updatedAt = updatedAt;
    }

    public static ConsumptionSummaryEntity fromDomain(ConsumptionSummary summary) {
        return new ConsumptionSummaryEntity(
                summary.getId(),
                summary.getEmployeeId(),
                summary.getPeriod(),
                summary.getConfirmedTotal(),
                summary.getUpdatedAt()
        );
    }

    public ConsumptionSummary toDomain() {
        return new ConsumptionSummary(
                this.id,
                this.employeeId,
                this.period != null ? this.period.trim() : null,
                this.confirmedTotal,
                this.updatedAt
        );
    }
}