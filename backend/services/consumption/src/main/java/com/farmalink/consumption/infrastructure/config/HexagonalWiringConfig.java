package com.farmalink.consumption.infrastructure.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.farmalink.consumption.application.command.RecordConfirmedConsumptionCommandHandler;
import com.farmalink.consumption.application.command.RegisterPurchaseCommandHandler;
import com.farmalink.consumption.application.query.GetConsumptionSummaryQueryService;
import com.farmalink.consumption.application.query.GetPurchaseByIdQueryService;
import com.farmalink.consumption.application.query.ListPurchasesQueryService;
import com.farmalink.consumption.application.service.ConsumptionPurchaseService;
import com.farmalink.consumption.application.service.ConsumptionSagaOutcomeService;
import com.farmalink.consumption.domain.port.in.GetConsumptionSummaryUseCase;
import com.farmalink.consumption.domain.port.in.GetPurchaseUseCase;
import com.farmalink.consumption.domain.port.in.HandleQuotaSagaOutcomeUseCase;
import com.farmalink.consumption.domain.port.in.ListPurchasesUseCase;
import com.farmalink.consumption.domain.port.in.RecordConfirmedConsumptionUseCase;
import com.farmalink.consumption.domain.port.in.RegisterPurchaseUseCase;
import com.farmalink.consumption.domain.port.out.ConsumptionSummaryRepositoryPort;
import com.farmalink.consumption.domain.port.out.OutboxEventPublisherPort;
import com.farmalink.consumption.domain.port.out.OutboxEventRepositoryPort;
import com.farmalink.consumption.domain.port.out.PharmacyVerificationPort;
import com.farmalink.consumption.domain.port.out.ProcessedMessageRepositoryPort;
import com.farmalink.consumption.domain.port.out.PurchaseRepositoryPort;
import com.farmalink.consumption.infrastructure.adapter.in.messaging.ConsumptionConfirmedSummaryListener;
import com.farmalink.consumption.infrastructure.adapter.in.messaging.QuotaSagaOutcomeListener;
import com.farmalink.consumption.infrastructure.adapter.out.client.ForwardAuthorizationInterceptor;
import com.farmalink.consumption.infrastructure.adapter.out.client.OrganizationPharmacyClientAdapter;
import com.farmalink.consumption.infrastructure.adapter.out.messaging.OutboxMessageRelayer;
import com.farmalink.consumption.infrastructure.adapter.out.messaging.RabbitOutboxEventPublisher;
import com.farmalink.consumption.infrastructure.adapter.out.persistence.ConsumptionSummaryPersistenceAdapter;
import com.farmalink.consumption.infrastructure.adapter.out.persistence.OutboxEventPersistenceAdapter;
import com.farmalink.consumption.infrastructure.adapter.out.persistence.ProcessedMessagePersistenceAdapter;
import com.farmalink.consumption.infrastructure.adapter.out.persistence.PurchasePersistenceAdapter;
import com.farmalink.consumption.infrastructure.adapter.out.persistence.SpringDataConsumptionRepository;
import com.farmalink.consumption.infrastructure.adapter.out.persistence.SpringDataConsumptionSummaryRepository;
import com.farmalink.consumption.infrastructure.adapter.out.persistence.SpringDataOutboxEventRepository;
import com.farmalink.consumption.infrastructure.adapter.out.persistence.SpringDataProcessedMessageRepository;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.web.client.RestClient;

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
    public ConsumptionSummaryRepositoryPort consumptionSummaryRepositoryPort(
            SpringDataConsumptionSummaryRepository repository
    ) {
        return new ConsumptionSummaryPersistenceAdapter(repository);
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
    public PharmacyVerificationPort pharmacyVerificationPort(
            RestClient.Builder restClientBuilder,
            @Value("${app.services.organization.url:http://localhost:8082}") String organizationBaseUrl
    ) {
        RestClient client = restClientBuilder
                .baseUrl(organizationBaseUrl)
                .requestInterceptor(new ForwardAuthorizationInterceptor())
                .build();
        return new OrganizationPharmacyClientAdapter(client);
    }

    @Bean
    public ConsumptionPurchaseService consumptionPurchaseService(
            PurchaseRepositoryPort purchaseRepositoryPort,
            OutboxEventRepositoryPort outboxEventRepositoryPort,
            PharmacyVerificationPort pharmacyVerificationPort,
            ObjectMapper objectMapper
    ) {
        return new ConsumptionPurchaseService(
                purchaseRepositoryPort,
                outboxEventRepositoryPort,
                pharmacyVerificationPort,
                objectMapper
        );
    }

    @Bean
    public RegisterPurchaseUseCase registerPurchaseUseCase(ConsumptionPurchaseService consumptionPurchaseService) {
        return new RegisterPurchaseCommandHandler(consumptionPurchaseService);
    }

    @Bean
    public GetPurchaseUseCase getPurchaseUseCase(ConsumptionPurchaseService consumptionPurchaseService) {
        return new GetPurchaseByIdQueryService(consumptionPurchaseService);
    }

    @Bean
    public ListPurchasesUseCase listPurchasesUseCase(PurchaseRepositoryPort purchaseRepositoryPort) {
        return new ListPurchasesQueryService(purchaseRepositoryPort);
    }

    @Bean
    public RecordConfirmedConsumptionUseCase recordConfirmedConsumptionUseCase(
            ConsumptionSummaryRepositoryPort consumptionSummaryRepositoryPort,
            ProcessedMessageRepositoryPort processedMessageRepositoryPort,
            PurchaseRepositoryPort purchaseRepositoryPort
    ) {
        return new RecordConfirmedConsumptionCommandHandler(
                consumptionSummaryRepositoryPort,
                processedMessageRepositoryPort,
                purchaseRepositoryPort
        );
    }

    @Bean
    public GetConsumptionSummaryUseCase getConsumptionSummaryUseCase(
            ConsumptionSummaryRepositoryPort consumptionSummaryRepositoryPort
    ) {
        return new GetConsumptionSummaryQueryService(consumptionSummaryRepositoryPort);
    }

    @Bean
    public ConsumptionConfirmedSummaryListener consumptionConfirmedSummaryListener(
            RecordConfirmedConsumptionUseCase recordConfirmedConsumptionUseCase,
            ObjectMapper objectMapper
    ) {
        return new ConsumptionConfirmedSummaryListener(recordConfirmedConsumptionUseCase, objectMapper);
    }

    @Bean
    public HandleQuotaSagaOutcomeUseCase handleQuotaSagaOutcomeUseCase(
            PurchaseRepositoryPort purchaseRepositoryPort,
            ProcessedMessageRepositoryPort processedMessageRepositoryPort,
            OutboxEventRepositoryPort outboxEventRepositoryPort,
            ObjectMapper objectMapper
    ) {
        return new ConsumptionSagaOutcomeService(
                purchaseRepositoryPort,
                processedMessageRepositoryPort,
                outboxEventRepositoryPort,
                objectMapper
        );
    }

    @Bean
    public QuotaSagaOutcomeListener quotaSagaOutcomeListener(
            HandleQuotaSagaOutcomeUseCase handleQuotaSagaOutcomeUseCase,
            ObjectMapper objectMapper
    ) {
        return new QuotaSagaOutcomeListener(handleQuotaSagaOutcomeUseCase, objectMapper);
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