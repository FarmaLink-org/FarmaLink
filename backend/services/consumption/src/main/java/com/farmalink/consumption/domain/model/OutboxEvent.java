package com.farmalink.consumption.domain.model;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public class OutboxEvent {

    private final String id;
    private final String aggregateId;
    private final String type;
    private final String payload;
    private final Instant createdAt;
    private Instant processedAt;

    public OutboxEvent(
            String id,
            String aggregateId,
            String type,
            String payload,
            Instant createdAt,
            Instant processedAt
    ) {
        this.id = (id != null && !id.isBlank()) ? id.trim() : UUID.randomUUID().toString();
        this.aggregateId = requireNonBlank(aggregateId, "aggregateId is required");
        this.type = requireNonBlank(type, "type is required");
        this.payload = requireNonBlank(payload, "payload is required");
        this.createdAt = Objects.requireNonNullElseGet(createdAt, Instant::now);
        this.processedAt = processedAt;
    }

    public static OutboxEvent pending(String aggregateId, String type, String payload, Instant createdAt) {
        return new OutboxEvent(UUID.randomUUID().toString(), aggregateId, type, payload, createdAt, null);
    }

    public void markProcessed(Instant processedAt) {
        this.processedAt = Objects.requireNonNullElseGet(processedAt, Instant::now);
    }

    public boolean isProcessed() {
        return this.processedAt != null;
    }

    public String getId() {
        return id;
    }

    public String getAggregateId() {
        return aggregateId;
    }

    public String getType() {
        return type;
    }

    public String getPayload() {
        return payload;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getProcessedAt() {
        return processedAt;
    }

    private static String requireNonBlank(String value, String message) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(message);
        }
        return value.trim();
    }
}