package com.farmalink.workforce.domain.port.out;

import com.farmalink.workforce.domain.model.OutboxEvent;
import java.util.List;

public interface OutboxEventRepositoryPort {
    OutboxEvent save(OutboxEvent event);
    List<OutboxEvent> findPendingOrderedByCreatedAt();
    long countPending();
}