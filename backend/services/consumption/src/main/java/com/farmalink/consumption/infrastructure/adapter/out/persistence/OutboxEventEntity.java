package com.farmalink.consumption.infrastructure.adapter.out.persistence;

import com.farmalink.consumption.domain.model.OutboxEvent;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "outbox_event")
public class OutboxEventEntity {

    @Id
    @Column(name = "id", length = 36, nullable = false)
    private String id;

    @Column(name = "aggregate_id", length = 20, nullable = false)
    private String aggregateId;

    @Column(name = "type", length = 80, nullable = false)
    private String type;

    @Column(name = "payload", columnDefinition = "TEXT", nullable = false)
    private String payload;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "processed_at")
    private Instant processedAt;

    protected OutboxEventEntity() {
    }

    public OutboxEventEntity(
            String id,
            String aggregateId,
            String type,
            String payload,
            Instant createdAt,
            Instant processedAt
    ) {
        this.id = id;
        this.aggregateId = aggregateId;
        this.type = type;
        this.payload = payload;
        this.createdAt = createdAt;
        this.processedAt = processedAt;
    }

    public static OutboxEventEntity fromDomain(OutboxEvent event) {
        return new OutboxEventEntity(
                event.getId(),
                event.getAggregateId(),
                event.getType(),
                event.getPayload(),
                event.getCreatedAt(),
                event.getProcessedAt()
        );
    }

    public OutboxEvent toDomain() {
        return new OutboxEvent(
                this.id,
                this.aggregateId,
                this.type,
                this.payload,
                this.createdAt,
                this.processedAt
        );
    }
}