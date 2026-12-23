package com.farmalink.consumption.application.query;

import com.farmalink.consumption.domain.model.ConsumptionSummary;
import com.farmalink.consumption.domain.port.in.GetConsumptionSummaryUseCase;
import com.farmalink.consumption.domain.port.out.ConsumptionSummaryRepositoryPort;
import java.util.List;
import java.util.Objects;
import org.springframework.transaction.annotation.Transactional;

public class GetConsumptionSummaryQueryService implements GetConsumptionSummaryUseCase {

    private final ConsumptionSummaryRepositoryPort summaryRepositoryPort;

    public GetConsumptionSummaryQueryService(ConsumptionSummaryRepositoryPort summaryRepositoryPort) {
        this.summaryRepositoryPort = Objects.requireNonNull(summaryRepositoryPort, "summaryRepositoryPort is required");
    }

    @Override
    @Transactional(readOnly = true)
    public List<ConsumptionSummary> getSummary(String employeeId, String period) {
        String cleanEmployee = employeeId != null ? employeeId.trim() : null;
        String cleanPeriod = period != null ? period.trim() : null;
        return summaryRepositoryPort.findAllSummaries(cleanEmployee, cleanPeriod);
    }
}