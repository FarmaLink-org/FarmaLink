package com.farmalink.consumption.infrastructure.adapter.in.messaging;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.farmalink.consumption.domain.port.in.RecordConfirmedConsumptionUseCase;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;
import org.springframework.amqp.rabbit.annotation.RabbitListener;

public class ConsumptionConfirmedSummaryListener {

    private final RecordConfirmedConsumptionUseCase recordConfirmedConsumptionUseCase;
    private final ObjectMapper objectMapper;

    public ConsumptionConfirmedSummaryListener(
            RecordConfirmedConsumptionUseCase recordConfirmedConsumptionUseCase,
            ObjectMapper objectMapper
    ) {
        this.recordConfirmedConsumptionUseCase = Objects.requireNonNull(
                recordConfirmedConsumptionUseCase,
                "recordConfirmedConsumptionUseCase is required"
        );
        this.objectMapper = Objects.requireNonNullElseGet(
                objectMapper,
                () -> new ObjectMapper().findAndRegisterModules()
        );
    }

    @RabbitListener(
            queues = "${app.messaging.consumption-confirmed-queue:consumption.confirmed.summary.q}",
            containerFactory = "sagaRetryListenerContainerFactory"
    )
    public void onConsumptionConfirmed(String rawPayload) throws Exception {
        JsonNode node = objectMapper.readTree(rawPayload);
        String messageId = node.path("messageId").asText(null);
        String purchaseId = node.path("purchaseId").asText(null);
        String employeeId = node.path("employeeId").asText(null);
        String period = node.hasNonNull("period") ? node.path("period").asText(null) : null;
        BigDecimal amount = node.hasNonNull("amount")
                ? new BigDecimal(node.path("amount").asText())
                : null;
        Instant occurredAt = node.hasNonNull("occurredAt")
                ? Instant.parse(node.path("occurredAt").asText())
                : Instant.now();

        recordConfirmedConsumptionUseCase.recordConfirmed(
                messageId,
                purchaseId,
                employeeId,
                period,
                amount,
                occurredAt
        );
    }
}