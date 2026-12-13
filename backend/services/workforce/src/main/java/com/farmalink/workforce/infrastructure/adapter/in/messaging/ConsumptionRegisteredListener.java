package com.farmalink.workforce.infrastructure.adapter.in.messaging;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.farmalink.workforce.domain.port.in.ConsumptionRegisteredEvent;
import com.farmalink.workforce.domain.port.in.ProcessConsumptionSagaUseCase;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;
import org.springframework.amqp.rabbit.annotation.RabbitListener;

public class ConsumptionRegisteredListener {

    private final ProcessConsumptionSagaUseCase sagaUseCase;
    private final ObjectMapper objectMapper;

    public ConsumptionRegisteredListener(ProcessConsumptionSagaUseCase sagaUseCase, ObjectMapper objectMapper) {
        this.sagaUseCase = Objects.requireNonNull(sagaUseCase, "sagaUseCase is required");
        this.objectMapper = Objects.requireNonNullElseGet(
                objectMapper,
                () -> new ObjectMapper().findAndRegisterModules()
        );
    }

    @RabbitListener(queues = "${app.messaging.consumption-registered-queue:workforce.consumption.registered.q}")
    public void onConsumptionRegistered(String rawPayload) throws Exception {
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

        sagaUseCase.handle(new ConsumptionRegisteredEvent(messageId, occurredAt, purchaseId, employeeId, amount));
    }
}