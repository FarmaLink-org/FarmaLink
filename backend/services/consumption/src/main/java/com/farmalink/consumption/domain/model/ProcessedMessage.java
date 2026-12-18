package com.farmalink.consumption.domain.model;

import java.time.Instant;
import java.util.Objects;

public class ProcessedMessage {

    private final String messageId;
    private final String eventType;
    private final Instant processedAt;

    public ProcessedMessage(String messageId, String eventType, Instant processedAt) {
        this.messageId = requireNonBlank(messageId, "messageId is required");
        this.eventType = requireNonBlank(eventType, "eventType is required");
        this.processedAt = Objects.requireNonNullElseGet(processedAt, Instant::now);
    }

    public String getMessageId() {
        return messageId;
    }

    public String getEventType() {
        return eventType;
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