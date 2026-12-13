package com.farmalink.consumption.domain.port.out;

import com.farmalink.consumption.domain.model.OutboxEvent;
import java.util.List;

public interface OutboxEventRepositoryPort {
    OutboxEvent save(OutboxEvent event);
    List<OutboxEvent> findPendingOrderedByCreatedAt();
    long countPending();
}