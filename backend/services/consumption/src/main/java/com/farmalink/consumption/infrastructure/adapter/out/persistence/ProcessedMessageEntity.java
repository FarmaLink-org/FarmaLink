package com.farmalink.consumption.infrastructure.adapter.out.persistence;

import com.farmalink.consumption.domain.model.ProcessedMessage;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "processed_message")
public class ProcessedMessageEntity {

    @Id
    @Column(name = "message_id", length = 64, nullable = false)
    private String messageId;

    @Column(name = "event_type", length = 80, nullable = false)
    private String eventType;

    @Column(name = "processed_at", nullable = false)
    private Instant processedAt;

    protected ProcessedMessageEntity() {
    }

    public ProcessedMessageEntity(String messageId, String eventType, Instant processedAt) {
        this.messageId = messageId;
        this.eventType = eventType;
        this.processedAt = processedAt;
    }

    public static ProcessedMessageEntity fromDomain(ProcessedMessage domain) {
        return new ProcessedMessageEntity(domain.getMessageId(), domain.getEventType(), domain.getProcessedAt());
    }

    public ProcessedMessage toDomain() {
        return new ProcessedMessage(this.messageId, this.eventType, this.processedAt);
    }
}