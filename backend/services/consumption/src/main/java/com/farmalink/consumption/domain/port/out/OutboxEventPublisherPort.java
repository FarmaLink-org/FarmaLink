package com.farmalink.consumption.domain.port.out;

import com.farmalink.consumption.domain.model.OutboxEvent;

public interface OutboxEventPublisherPort {
    void publish(OutboxEvent event);
}