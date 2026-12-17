package com.farmalink.consumption.infrastructure.adapter.out.persistence;

import com.farmalink.consumption.domain.model.ConsumptionSummary;
import com.farmalink.consumption.domain.port.out.ConsumptionSummaryRepositoryPort;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

public class ConsumptionSummaryPersistenceAdapter implements ConsumptionSummaryRepositoryPort {

    private final SpringDataConsumptionSummaryRepository repository;

    public ConsumptionSummaryPersistenceAdapter(SpringDataConsumptionSummaryRepository repository) {
        this.repository = Objects.requireNonNull(repository, "repository is required");
    }

    @Override
    public Optional<ConsumptionSummary> findByEmployeeIdAndPeriod(String employeeId, String period) {
        return repository.findByEmployeeIdAndPeriod(employeeId, period).map(ConsumptionSummaryEntity::toDomain);
    }

    @Override
    public List<ConsumptionSummary> findAllSummaries(String employeeId, String period) {
        boolean hasEmployee = employeeId != null && !employeeId.isBlank();
        boolean hasPeriod = period != null && !period.isBlank();

        if (hasEmployee && hasPeriod) {
            return repository.findByEmployeeIdAndPeriod(employeeId, period)
                    .map(ConsumptionSummaryEntity::toDomain)
                    .map(List::of)
                    .orElseGet(List::of);
        }
        if (hasEmployee) {
            return repository.findByEmployeeIdOrderByPeriodDesc(employeeId).stream()
                    .map(ConsumptionSummaryEntity::toDomain)
                    .toList();
        }
        if (hasPeriod) {
            return repository.findByPeriodOrderByEmployeeIdAsc(period).stream()
                    .map(ConsumptionSummaryEntity::toDomain)
                    .toList();
        }
        return repository.findAllByOrderByEmployeeIdAscPeriodDesc().stream()
                .map(ConsumptionSummaryEntity::toDomain)
                .toList();
    }

    @Override
    public ConsumptionSummary save(ConsumptionSummary summary) {
        return repository.save(ConsumptionSummaryEntity.fromDomain(summary)).toDomain();
    }
}