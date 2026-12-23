package com.farmalink.consumption.infrastructure.adapter.out.messaging;

import com.farmalink.consumption.domain.model.OutboxEvent;
import com.farmalink.consumption.domain.port.out.OutboxEventPublisherPort;
import com.farmalink.consumption.domain.port.out.OutboxEventRepositoryPort;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.transaction.annotation.Transactional;

public class OutboxMessageRelayer {

    private static final Logger log = LoggerFactory.getLogger(OutboxMessageRelayer.class);

    private final OutboxEventRepositoryPort outboxEventRepositoryPort;
    private final OutboxEventPublisherPort outboxEventPublisherPort;

    public OutboxMessageRelayer(
            OutboxEventRepositoryPort outboxEventRepositoryPort,
            OutboxEventPublisherPort outboxEventPublisherPort
    ) {
        this.outboxEventRepositoryPort = Objects.requireNonNull(
                outboxEventRepositoryPort,
                "outboxEventRepositoryPort is required"
        );
        this.outboxEventPublisherPort = Objects.requireNonNull(
                outboxEventPublisherPort,
                "outboxEventPublisherPort is required"
        );
    }

    @Scheduled(fixedDelay = 1000)
    @Transactional
    public void relayPendingEvents() {
        List<OutboxEvent> pendingEvents = outboxEventRepositoryPort.findPendingOrderedByCreatedAt();
        for (OutboxEvent event : pendingEvents) {
            try {
                outboxEventPublisherPort.publish(event);
                event.markProcessed(Instant.now());
                outboxEventRepositoryPort.save(event);
            } catch (Exception ex) {
                log.warn("Failed to relay outbox event id={} type={}: {}", event.getId(), event.getType(), ex.getMessage());
            }
        }
    }
}