package com.farmalink.consumption.domain.port.in;

import com.farmalink.consumption.domain.model.ConsumptionSummary;
import java.util.List;

public interface GetConsumptionSummaryUseCase {
    List<ConsumptionSummary> getSummary(String employeeId, String period);
}