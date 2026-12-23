package com.farmalink.consumption.domain.port.out;

import com.farmalink.consumption.domain.model.ConsumptionSummary;
import java.util.List;
import java.util.Optional;

public interface ConsumptionSummaryRepositoryPort {
    Optional<ConsumptionSummary> findByEmployeeIdAndPeriod(String employeeId, String period);
    List<ConsumptionSummary> findAllSummaries(String employeeId, String period);
    ConsumptionSummary save(ConsumptionSummary summary);
}