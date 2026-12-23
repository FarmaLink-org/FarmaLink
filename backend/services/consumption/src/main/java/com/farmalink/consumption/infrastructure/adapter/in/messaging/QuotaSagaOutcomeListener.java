package com.farmalink.consumption.infrastructure.adapter.in.messaging;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.farmalink.consumption.domain.port.in.HandleQuotaSagaOutcomeUseCase;
import com.farmalink.consumption.domain.port.in.QuotaRejectedEvent;
import com.farmalink.consumption.domain.port.in.QuotaReservedEvent;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;
import org.springframework.amqp.rabbit.annotation.RabbitListener;

public class QuotaSagaOutcomeListener {

    private final HandleQuotaSagaOutcomeUseCase sagaOutcomeUseCase;
    private final ObjectMapper objectMapper;

    public QuotaSagaOutcomeListener(HandleQuotaSagaOutcomeUseCase sagaOutcomeUseCase, ObjectMapper objectMapper) {
        this.sagaOutcomeUseCase = Objects.requireNonNull(sagaOutcomeUseCase, "sagaOutcomeUseCase is required");
        this.objectMapper = Objects.requireNonNullElseGet(
                objectMapper,
                () -> new ObjectMapper().findAndRegisterModules()
        );
    }

    @RabbitListener(
            queues = "${app.messaging.quota-reserved-queue:consumption.quota.reserved.q}",
            containerFactory = "sagaRetryListenerContainerFactory"
    )
    public void onQuotaReserved(String rawPayload) throws Exception {
        JsonNode node = objectMapper.readTree(rawPayload);
        String messageId = node.path("messageId").asText(null);
        Instant occurredAt = node.hasNonNull("occurredAt")
                ? Instant.parse(node.path("occurredAt").asText())
                : Instant.now();
        String purchaseId = node.path("purchaseId").asText(null);
        String employeeId = node.path("employeeId").asText(null);
        BigDecimal amount = node.hasNonNull("amount")
                ? new BigDecimal(node.path("amount").asText())
                : BigDecimal.ZERO;

        sagaOutcomeUseCase.onQuotaReserved(new QuotaReservedEvent(messageId, occurredAt, purchaseId, employeeId, amount));
    }

    @RabbitListener(
            queues = "${app.messaging.quota-rejected-queue:consumption.quota.rejected.q}",
            containerFactory = "sagaRetryListenerContainerFactory"
    )
    public void onQuotaRejected(String rawPayload) throws Exception {
        JsonNode node = objectMapper.readTree(rawPayload);
        String messageId = node.path("messageId").asText(null);
        Instant occurredAt = node.hasNonNull("occurredAt")
                ? Instant.parse(node.path("occurredAt").asText())
                : Instant.now();
        String purchaseId = node.path("purchaseId").asText(null);
        String employeeId = node.path("employeeId").asText(null);
        BigDecimal amount = node.hasNonNull("amount")
                ? new BigDecimal(node.path("amount").asText())
                : BigDecimal.ZERO;
        String reason = node.path("reason").asText(null);

        sagaOutcomeUseCase.onQuotaRejected(
                new QuotaRejectedEvent(messageId, occurredAt, purchaseId, employeeId, amount, reason)
        );
    }
}