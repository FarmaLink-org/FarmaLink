package com.farmalink.consumption.domain.port.in;

public interface HandleQuotaSagaOutcomeUseCase {
    void onQuotaReserved(QuotaReservedEvent event);
    void onQuotaRejected(QuotaRejectedEvent event);
}