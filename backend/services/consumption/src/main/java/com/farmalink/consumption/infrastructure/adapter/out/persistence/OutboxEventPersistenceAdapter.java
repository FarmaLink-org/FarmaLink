package com.farmalink.consumption.infrastructure.adapter.out.persistence;

import com.farmalink.consumption.domain.model.OutboxEvent;
import com.farmalink.consumption.domain.port.out.OutboxEventRepositoryPort;
import java.util.List;
import java.util.Objects;

public class OutboxEventPersistenceAdapter implements OutboxEventRepositoryPort {

    private final SpringDataOutboxEventRepository repository;

    public OutboxEventPersistenceAdapter(SpringDataOutboxEventRepository repository) {
        this.repository = Objects.requireNonNull(repository, "repository is required");
    }

    @Override
    public OutboxEvent save(OutboxEvent event) {
        return repository.save(OutboxEventEntity.fromDomain(event)).toDomain();
    }

    @Override
    public List<OutboxEvent> findPendingOrderedByCreatedAt() {
        return repository.findByProcessedAtIsNullOrderByCreatedAtAsc().stream()
                .map(OutboxEventEntity::toDomain)
                .toList();
    }

    @Override
    public long countPending() {
        return repository.countByProcessedAtIsNull();
    }
}