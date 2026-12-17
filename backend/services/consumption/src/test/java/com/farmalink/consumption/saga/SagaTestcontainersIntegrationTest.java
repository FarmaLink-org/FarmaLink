package com.farmalink.consumption.saga;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.farmalink.consumption.domain.model.Purchase;
import com.farmalink.consumption.domain.model.PurchaseItem;
import com.farmalink.consumption.domain.model.PurchaseStatus;
import com.farmalink.consumption.domain.port.in.GetConsumptionSummaryUseCase;
import com.farmalink.consumption.domain.port.in.HandleQuotaSagaOutcomeUseCase;
import com.farmalink.consumption.domain.port.in.QuotaRejectedEvent;
import com.farmalink.consumption.domain.port.in.QuotaReservedEvent;
import com.farmalink.consumption.domain.port.in.RecordConfirmedConsumptionUseCase;
import com.farmalink.consumption.domain.port.out.PharmacyVerificationPort;
import com.farmalink.consumption.domain.port.out.PurchaseRepositoryPort;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.rabbit.core.RabbitAdmin;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.containers.RabbitMQContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Testcontainers(disabledWithoutDocker = true)
@ActiveProfiles("test")
@SpringBootTest(properties = {
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.rabbitmq.listener.simple.auto-startup=false"
})
class SagaTestcontainersIntegrationTest {

    private static final BigDecimal MONTHLY_QUOTA_LIMIT = new BigDecimal("100.00");

    @Container
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine")
            .withDatabaseName("farmalink_consumption")
            .withUsername("farmalink")
            .withPassword("farmalink");

    @Container
    static final RabbitMQContainer RABBIT = new RabbitMQContainer("rabbitmq:3.13-management-alpine");

    @DynamicPropertySource
    static void configureContainers(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
        registry.add("spring.datasource.driver-class-name", () -> "org.postgresql.Driver");
        registry.add("spring.jpa.database-platform", () -> "org.hibernate.dialect.PostgreSQLDialect");

        registry.add("spring.rabbitmq.host", RABBIT::getHost);
        registry.add("spring.rabbitmq.port", RABBIT::getAmqpPort);
        registry.add("spring.rabbitmq.username", RABBIT::getAdminUsername);
        registry.add("spring.rabbitmq.password", RABBIT::getAdminPassword);
    }

    @MockBean
    PharmacyVerificationPort pharmacyVerificationPort;

    @Autowired
    PurchaseRepositoryPort purchaseRepositoryPort;

    @Autowired
    HandleQuotaSagaOutcomeUseCase handleQuotaSagaOutcomeUseCase;

    @Autowired
    RecordConfirmedConsumptionUseCase recordConfirmedConsumptionUseCase;

    @Autowired
    GetConsumptionSummaryUseCase getConsumptionSummaryUseCase;

    @Autowired
    RabbitTemplate rabbitTemplate;

    @Autowired
    ObjectMapper objectMapper;

    @Test
    void shouldConfirmWithinQuotaRejectOverQuotaAndDeduplicateDuplicateMessages() throws Exception {
        RabbitAdmin admin = new RabbitAdmin(rabbitTemplate);
        DirectExchange exchange = new DirectExchange("farmalink.consumption", true, false);
        Queue reservedQueue = new Queue("consumption.quota.reserved.q", true);
        admin.declareExchange(exchange);
        admin.declareQueue(reservedQueue);
        admin.declareBinding(BindingBuilder.bind(reservedQueue).to(exchange).with("quota.reserved"));

        Purchase withinQuotaPurchase = new Purchase(
                "PUR-TC-1", "COMP-1", "PHARM-1", "BR-1", "EMP-1",
                new BigDecimal("40.00"), Instant.parse("2026-12-10T12:00:00Z"),
                "2026-12", PurchaseStatus.PENDING, "cajero@farmalink.ec", null,
                List.of(new PurchaseItem(null, "MED-1", "Paracetamol", "General", 2, new BigDecimal("20.00")))
        );
        purchaseRepositoryPort.save(withinQuotaPurchase);

        assertTrue(withinQuotaPurchase.getTotal().compareTo(MONTHLY_QUOTA_LIMIT) <= 0);
        QuotaReservedEvent reservedEvent = new QuotaReservedEvent(
                "MSG-TC-1", Instant.parse("2026-12-10T12:01:00Z"),
                "PUR-TC-1", "EMP-1", new BigDecimal("40.00")
        );
        rabbitTemplate.convertAndSend("farmalink.consumption", "quota.reserved", objectMapper.writeValueAsString(reservedEvent));

        handleQuotaSagaOutcomeUseCase.onQuotaReserved(reservedEvent);
        recordConfirmedConsumptionUseCase.recordConfirmed(
                "MSG-TC-1", "PUR-TC-1", "EMP-1", "2026-12", new BigDecimal("40.00"), Instant.parse("2026-12-10T12:01:00Z")
        );

        Purchase afterConfirm = purchaseRepositoryPort.findById("PUR-TC-1").orElseThrow();
        assertEquals(PurchaseStatus.CONFIRMED, afterConfirm.getStatus());

        handleQuotaSagaOutcomeUseCase.onQuotaReserved(reservedEvent);
        recordConfirmedConsumptionUseCase.recordConfirmed(
                "MSG-TC-1", "PUR-TC-1", "EMP-1", "2026-12", new BigDecimal("40.00"), Instant.parse("2026-12-10T12:01:00Z")
        );

        var summaries = getConsumptionSummaryUseCase.getSummary("EMP-1", "2026-12");
        assertEquals(1, summaries.size());
        assertEquals(0, new BigDecimal("40.00").compareTo(summaries.get(0).getConfirmedTotal()));

        Purchase overQuotaPurchase = new Purchase(
                "PUR-TC-2", "COMP-1", "PHARM-1", "BR-1", "EMP-2",
                new BigDecimal("120.00"), Instant.parse("2026-12-10T12:05:00Z"),
                "2026-12", PurchaseStatus.PENDING, "cajero@farmalink.ec", null,
                List.of(new PurchaseItem(null, "MED-2", "Tratamiento", "Especial", 1, new BigDecimal("120.00")))
        );
        purchaseRepositoryPort.save(overQuotaPurchase);

        assertTrue(overQuotaPurchase.getTotal().compareTo(MONTHLY_QUOTA_LIMIT) > 0);
        handleQuotaSagaOutcomeUseCase.onQuotaRejected(new QuotaRejectedEvent(
                "MSG-TC-2", Instant.parse("2026-12-10T12:06:00Z"),
                "PUR-TC-2", "EMP-2", new BigDecimal("120.00"), "QUOTA_EXCEEDED"
        ));

        Purchase afterReject = purchaseRepositoryPort.findById("PUR-TC-2").orElseThrow();
        assertEquals(PurchaseStatus.REJECTED, afterReject.getStatus());
        assertEquals("QUOTA_EXCEEDED", afterReject.getVoidReason());
    }
}