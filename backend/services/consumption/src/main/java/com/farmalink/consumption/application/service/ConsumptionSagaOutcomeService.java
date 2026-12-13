package com.farmalink.consumption.application.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.farmalink.consumption.domain.model.OutboxEvent;
import com.farmalink.consumption.domain.model.ProcessedMessage;
import com.farmalink.consumption.domain.model.Purchase;
import com.farmalink.consumption.domain.port.in.HandleQuotaSagaOutcomeUseCase;
import com.farmalink.consumption.domain.port.in.QuotaRejectedEvent;
import com.farmalink.consumption.domain.port.in.QuotaReservedEvent;
import com.farmalink.consumption.domain.port.out.OutboxEventRepositoryPort;
import com.farmalink.consumption.domain.port.out.ProcessedMessageRepositoryPort;
import com.farmalink.consumption.domain.port.out.PurchaseRepositoryPort;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.transaction.annotation.Transactional;

public class ConsumptionSagaOutcomeService implements HandleQuotaSagaOutcomeUseCase {

    public static final String EVENT_QUOTA_RESERVED = "quota.reserved";
    public static final String EVENT_QUOTA_REJECTED = "quota.rejected";
    public static final String EVENT_CONSUMPTION_CONFIRMED = "consumption.confirmed";

    private static final Logger log = LoggerFactory.getLogger(ConsumptionSagaOutcomeService.class);

    private final PurchaseRepositoryPort purchaseRepositoryPort;
    private final ProcessedMessageRepositoryPort processedMessageRepositoryPort;
    private final OutboxEventRepositoryPort outboxEventRepositoryPort;
    private final ObjectMapper objectMapper;

    public ConsumptionSagaOutcomeService(
            PurchaseRepositoryPort purchaseRepositoryPort,
            ProcessedMessageRepositoryPort processedMessageRepositoryPort,
            OutboxEventRepositoryPort outboxEventRepositoryPort,
            ObjectMapper objectMapper
    ) {
        this.purchaseRepositoryPort = Objects.requireNonNull(
                purchaseRepositoryPort,
                "purchaseRepositoryPort is required"
        );
        this.processedMessageRepositoryPort = Objects.requireNonNull(
                processedMessageRepositoryPort,
                "processedMessageRepositoryPort is required"
        );
        this.outboxEventRepositoryPort = Objects.requireNonNull(
                outboxEventRepositoryPort,
                "outboxEventRepositoryPort is required"
        );
        this.objectMapper = Objects.requireNonNullElseGet(
                objectMapper,
                () -> new ObjectMapper().findAndRegisterModules()
        );
    }

    @Override
    @Transactional
    public void onQuotaReserved(QuotaReservedEvent event) {
        Objects.requireNonNull(event, "event is required");
        String messageId = requireNonBlank(event.messageId(), "messageId is required");
        if (processedMessageRepositoryPort.existsByMessageId(messageId)) {
            log.info("Duplicate quota.reserved messageId={} ignored", messageId);
            return;
        }

        Purchase purchase = purchaseRepositoryPort.findById(event.purchaseId())
                .orElseThrow(() -> new PurchaseNotFoundException(event.purchaseId()));
        purchase.confirm();
        Purchase saved = purchaseRepositoryPort.save(purchase);

        Instant now = Instant.now();
        String payload = serializeConfirmedPayload(
                UUID.randomUUID().toString(),
                now,
                saved.getId(),
                saved.getEmployeeId(),
                saved.getTotal()
        );
        outboxEventRepositoryPort.save(
                OutboxEvent.pending(saved.getId(), EVENT_CONSUMPTION_CONFIRMED, payload, now)
        );
        processedMessageRepositoryPort.save(
                new ProcessedMessage(messageId, EVENT_QUOTA_RESERVED, now)
        );
    }

    @Override
    @Transactional
    public void onQuotaRejected(QuotaRejectedEvent event) {
        Objects.requireNonNull(event, "event is required");
        String messageId = requireNonBlank(event.messageId(), "messageId is required");
        if (processedMessageRepositoryPort.existsByMessageId(messageId)) {
            log.info("Duplicate quota.rejected messageId={} ignored", messageId);
            return;
        }

        Purchase purchase = purchaseRepositoryPort.findById(event.purchaseId())
                .orElseThrow(() -> new PurchaseNotFoundException(event.purchaseId()));
        purchase.reject(event.reason());
        purchaseRepositoryPort.save(purchase);

        processedMessageRepositoryPort.save(
                new ProcessedMessage(messageId, EVENT_QUOTA_REJECTED, Instant.now())
        );
    }

    private String serializeConfirmedPayload(
            String outboxMessageId,
            Instant occurredAt,
            String purchaseId,
            String employeeId,
            BigDecimal amount
    ) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("messageId", outboxMessageId);
        body.put("occurredAt", occurredAt.toString());
        body.put("purchaseId", purchaseId);
        body.put("employeeId", employeeId);
        body.put("amount", amount);
        try {
            return objectMapper.writeValueAsString(body);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("Failed to serialize consumption.confirmed payload", ex);
        }
    }

    private static String requireNonBlank(String value, String message) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(message);
        }
        return value.trim();
    }
}