package com.farmalink.workforce.domain.port.out;

import com.farmalink.workforce.domain.model.OutboxEvent;

public interface OutboxEventPublisherPort {
    void publish(OutboxEvent event);
}