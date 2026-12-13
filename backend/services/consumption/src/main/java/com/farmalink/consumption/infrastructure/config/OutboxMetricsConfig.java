package com.farmalink.consumption.infrastructure.config;

import com.farmalink.consumption.domain.port.out.OutboxEventRepositoryPort;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OutboxMetricsConfig {

    @Bean
    public Gauge consumptionOutboxPendingGauge(
            MeterRegistry meterRegistry,
            OutboxEventRepositoryPort outboxEventRepositoryPort
    ) {
        return Gauge.builder("consumption.outbox.pending", outboxEventRepositoryPort, OutboxEventRepositoryPort::countPending)
                .description("Number of pending outbox events waiting to be relayed to RabbitMQ")
                .register(meterRegistry);
    }
}