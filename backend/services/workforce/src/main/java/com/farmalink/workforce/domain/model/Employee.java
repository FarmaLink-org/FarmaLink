package com.farmalink.workforce.domain.model;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.Objects;

public class Employee {

    private static final BigDecimal HALF = BigDecimal.valueOf(0.5);

    private final String id;
    private final String companyId;
    private final String name;
    private final String department;
    private final String position;
    private final BigDecimal quota;
    private BigDecimal reservedQuota;
    private final EmployeeStatus status;
    private final LocalDate offboardedAt;

    public Employee(
            String id,
            String companyId,
            String name,
            String department,
            String position,
            BigDecimal quota,
            EmployeeStatus status,
            LocalDate offboardedAt
    ) {
        this(id, companyId, name, department, position, quota, BigDecimal.ZERO, status, offboardedAt);
    }

    public Employee(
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
        this.id = requireNonBlank(id, "id is required");
        this.companyId = requireNonBlank(companyId, "companyId is required");
        this.name = requireNonBlank(name, "name is required");
        this.department = requireNonBlank(department, "department is required");
        this.position = (position != null && !position.isBlank()) ? position.trim() : null;
        this.quota = validateNonNegativeAmount(quota, "quota must be greater than or equal to 0");
        this.reservedQuota = validateNonNegativeAmount(
                reservedQuota != null ? reservedQuota : BigDecimal.ZERO,
                "reservedQuota must be greater than or equal to 0"
        );
        this.status = Objects.requireNonNull(status, "status is required");
        this.offboardedAt = offboardedAt;
    }

    public QuotaCalculation calculateQuota(LocalDate evaluatedOn) {
        LocalDate targetDate = evaluatedOn != null ? evaluatedOn : LocalDate.now();
        BigDecimal normalizedQuota = this.quota.setScale(2, RoundingMode.HALF_UP);
        BigDecimal normalizedReserved = this.reservedQuota.setScale(2, RoundingMode.HALF_UP);

        QuotaCalculation base = switch (this.status) {
            case ACTIVE -> new QuotaCalculation(
                    this.id,
                    this.companyId,
                    this.status,
                    normalizedQuota,
                    normalizedQuota,
                    this.offboardedAt,
                    targetDate,
                    "ACTIVE_FULL_QUOTA"
            );
            case OFFBOARDED_PENDING -> {
                boolean effectiveOffboard = this.offboardedAt != null && !targetDate.isBefore(this.offboardedAt);
                BigDecimal available = effectiveOffboard
                        ? normalizedQuota.multiply(HALF).setScale(2, RoundingMode.HALF_UP)
                        : normalizedQuota;
                String rule = effectiveOffboard
                        ? "OFFBOARDED_PENDING_HALF_QUOTA"
                        : "OFFBOARDED_PENDING_BEFORE_DATE_FULL_QUOTA";
                yield new QuotaCalculation(
                        this.id,
                        this.companyId,
                        this.status,
                        normalizedQuota,
                        available,
                        this.offboardedAt,
                        targetDate,
                        rule
                );
            }
            case OFFBOARDED_SETTLED -> new QuotaCalculation(
                    this.id,
                    this.companyId,
                    this.status,
                    normalizedQuota,
                    BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP),
                    this.offboardedAt,
                    targetDate,
                    "OFFBOARDED_SETTLED_ZERO_QUOTA"
            );
        };

        BigDecimal remaining = base.availableQuota().subtract(normalizedReserved);
        if (remaining.compareTo(BigDecimal.ZERO) < 0) {
            remaining = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        } else {
            remaining = remaining.setScale(2, RoundingMode.HALF_UP);
        }

        return new QuotaCalculation(
                base.employeeId(),
                base.companyId(),
                base.status(),
                base.assignedQuota(),
                remaining,
                base.offboardedAt(),
                base.evaluatedOn(),
                base.ruleApplied()
        );
    }

    public boolean canReserve(BigDecimal amount, LocalDate evaluatedOn) {
        if (this.status != EmployeeStatus.ACTIVE || amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            return false;
        }
        BigDecimal normalizedAmount = amount.setScale(2, RoundingMode.HALF_UP);
        BigDecimal available = calculateQuota(evaluatedOn).availableQuota();
        return available.compareTo(normalizedAmount) >= 0;
    }

    public void reserveQuota(BigDecimal amount, LocalDate evaluatedOn) {
        if (this.status != EmployeeStatus.ACTIVE) {
            throw new IllegalStateException("Employee is not ACTIVE");
        }
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("amount must be greater than 0");
        }
        BigDecimal normalizedAmount = amount.setScale(2, RoundingMode.HALF_UP);
        BigDecimal available = calculateQuota(evaluatedOn).availableQuota();
        if (available.compareTo(normalizedAmount) < 0) {
            throw new IllegalStateException("Insufficient available quota");
        }
        this.reservedQuota = this.reservedQuota.add(normalizedAmount).setScale(2, RoundingMode.HALF_UP);
    }

    public String getId() {
        return id;
    }

    public String getCompanyId() {
        return companyId;
    }

    public String getName() {
        return name;
    }

    public String getDepartment() {
        return department;
    }

    public String getPosition() {
        return position;
    }

    public BigDecimal getQuota() {
        return quota;
    }

    public BigDecimal getReservedQuota() {
        return reservedQuota;
    }

    public EmployeeStatus getStatus() {
        return status;
    }

    public LocalDate getOffboardedAt() {
        return offboardedAt;
    }

    private static String requireNonBlank(String value, String message) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(message);
        }
        return value.trim();
    }

    private static BigDecimal validateNonNegativeAmount(BigDecimal value, String message) {
        if (value == null || value.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException(message);
        }
        return value.setScale(2, RoundingMode.HALF_UP);
    }
}