package com.farmalink.consumption.infrastructure.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.farmalink.consumption.application.service.ConsumptionPurchaseService;
import com.farmalink.consumption.domain.port.out.OutboxEventPublisherPort;
import com.farmalink.consumption.domain.port.out.OutboxEventRepositoryPort;
import com.farmalink.consumption.domain.port.out.PurchaseRepositoryPort;
import com.farmalink.consumption.infrastructure.adapter.out.messaging.OutboxMessageRelayer;
import com.farmalink.consumption.infrastructure.adapter.out.messaging.RabbitOutboxEventPublisher;
import com.farmalink.consumption.infrastructure.adapter.out.persistence.OutboxEventPersistenceAdapter;
import com.farmalink.consumption.infrastructure.adapter.out.persistence.PurchasePersistenceAdapter;
import com.farmalink.consumption.infrastructure.adapter.out.persistence.SpringDataConsumptionRepository;
import com.farmalink.consumption.infrastructure.adapter.out.persistence.SpringDataOutboxEventRepository;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

@Configuration
@EnableScheduling
public class HexagonalWiringConfig {

    @Bean
    public ObjectMapper objectMapper() {
        return new ObjectMapper().findAndRegisterModules();
    }

    @Bean
    public PurchaseRepositoryPort purchaseRepositoryPort(SpringDataConsumptionRepository repository) {
        return new PurchasePersistenceAdapter(repository);
    }

    @Bean
    public OutboxEventRepositoryPort outboxEventRepositoryPort(SpringDataOutboxEventRepository repository) {
        return new OutboxEventPersistenceAdapter(repository);
    }

    @Bean
    public ConsumptionPurchaseService consumptionPurchaseService(
            PurchaseRepositoryPort purchaseRepositoryPort,
            OutboxEventRepositoryPort outboxEventRepositoryPort,
            ObjectMapper objectMapper
    ) {
        return new ConsumptionPurchaseService(purchaseRepositoryPort, outboxEventRepositoryPort, objectMapper);
    }

    @Bean
    public OutboxEventPublisherPort outboxEventPublisherPort(
            RabbitTemplate rabbitTemplate,
            @Value("${app.messaging.exchange:farmalink.consumption}") String exchangeName
    ) {
        return new RabbitOutboxEventPublisher(rabbitTemplate, exchangeName);
    }

    @Bean
    public OutboxMessageRelayer outboxMessageRelayer(
            OutboxEventRepositoryPort outboxEventRepositoryPort,
            OutboxEventPublisherPort outboxEventPublisherPort
    ) {
        return new OutboxMessageRelayer(outboxEventRepositoryPort, outboxEventPublisherPort);
    }
}