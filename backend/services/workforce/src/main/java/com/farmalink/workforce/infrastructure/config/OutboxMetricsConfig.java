package com.farmalink.workforce.infrastructure.config;

import com.farmalink.workforce.domain.port.out.OutboxEventRepositoryPort;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OutboxMetricsConfig {

    @Bean
    public Gauge workforceOutboxPendingGauge(
            MeterRegistry meterRegistry,
            OutboxEventRepositoryPort outboxEventRepositoryPort
    ) {
        return Gauge.builder("workforce.outbox.pending", outboxEventRepositoryPort, OutboxEventRepositoryPort::countPending)
                .description("Number of pending workforce SAGA outbox events waiting to be relayed to RabbitMQ")
                .register(meterRegistry);
    }
}