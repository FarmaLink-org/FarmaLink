package com.farmalink.workforce.infrastructure.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.farmalink.workforce.application.service.WorkforceEmployeeService;
import com.farmalink.workforce.application.service.WorkforceSagaService;
import com.farmalink.workforce.domain.port.in.ProcessConsumptionSagaUseCase;
import com.farmalink.workforce.domain.port.out.EmployeeRepositoryPort;
import com.farmalink.workforce.domain.port.out.OutboxEventPublisherPort;
import com.farmalink.workforce.domain.port.out.OutboxEventRepositoryPort;
import com.farmalink.workforce.domain.port.out.ProcessedMessageRepositoryPort;
import com.farmalink.workforce.infrastructure.adapter.in.messaging.ConsumptionRegisteredListener;
import com.farmalink.workforce.infrastructure.adapter.out.messaging.OutboxMessageRelayer;
import com.farmalink.workforce.infrastructure.adapter.out.messaging.RabbitOutboxEventPublisher;
import com.farmalink.workforce.infrastructure.adapter.out.persistence.EmployeePersistenceAdapter;
import com.farmalink.workforce.infrastructure.adapter.out.persistence.OutboxEventPersistenceAdapter;
import com.farmalink.workforce.infrastructure.adapter.out.persistence.ProcessedMessagePersistenceAdapter;
import com.farmalink.workforce.infrastructure.adapter.out.persistence.SpringDataEmployeeRepository;
import com.farmalink.workforce.infrastructure.adapter.out.persistence.SpringDataOutboxEventRepository;
import com.farmalink.workforce.infrastructure.adapter.out.persistence.SpringDataProcessedMessageRepository;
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
    public EmployeeRepositoryPort employeeRepositoryPort(SpringDataEmployeeRepository repository) {
        return new EmployeePersistenceAdapter(repository);
    }

    @Bean
    public WorkforceEmployeeService workforceEmployeeService(EmployeeRepositoryPort employeeRepositoryPort) {
        return new WorkforceEmployeeService(employeeRepositoryPort);
    }

    @Bean
    public ProcessedMessageRepositoryPort processedMessageRepositoryPort(
            SpringDataProcessedMessageRepository repository
    ) {
        return new ProcessedMessagePersistenceAdapter(repository);
    }

    @Bean
    public OutboxEventRepositoryPort outboxEventRepositoryPort(SpringDataOutboxEventRepository repository) {
        return new OutboxEventPersistenceAdapter(repository);
    }

    @Bean
    public ProcessConsumptionSagaUseCase processConsumptionSagaUseCase(
            EmployeeRepositoryPort employeeRepositoryPort,
            ProcessedMessageRepositoryPort processedMessageRepositoryPort,
            OutboxEventRepositoryPort outboxEventRepositoryPort,
            ObjectMapper objectMapper
    ) {
        return new WorkforceSagaService(
                employeeRepositoryPort,
                processedMessageRepositoryPort,
                outboxEventRepositoryPort,
                objectMapper
        );
    }

    @Bean
    public ConsumptionRegisteredListener consumptionRegisteredListener(
            ProcessConsumptionSagaUseCase processConsumptionSagaUseCase,
            ObjectMapper objectMapper
    ) {
        return new ConsumptionRegisteredListener(processConsumptionSagaUseCase, objectMapper);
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