package com.farmalink.workforce.domain.port.in;

public interface ProcessConsumptionSagaUseCase {
    void handle(ConsumptionRegisteredEvent event);
}