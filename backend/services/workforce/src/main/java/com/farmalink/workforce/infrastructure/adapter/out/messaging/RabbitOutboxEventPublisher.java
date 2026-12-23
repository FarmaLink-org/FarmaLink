package com.farmalink.workforce.infrastructure.adapter.out.messaging;

import com.farmalink.workforce.domain.model.OutboxEvent;
import com.farmalink.workforce.domain.port.out.OutboxEventPublisherPort;
import java.nio.charset.StandardCharsets;
import java.util.Objects;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageDeliveryMode;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.core.RabbitTemplate;

public class RabbitOutboxEventPublisher implements OutboxEventPublisherPort {

    private final RabbitTemplate rabbitTemplate;
    private final String exchangeName;

    public RabbitOutboxEventPublisher(RabbitTemplate rabbitTemplate, String exchangeName) {
        this.rabbitTemplate = Objects.requireNonNull(rabbitTemplate, "rabbitTemplate is required");
        this.exchangeName = Objects.requireNonNull(exchangeName, "exchangeName is required");
    }

    @Override
    public void publish(OutboxEvent event) {
        Objects.requireNonNull(event, "event is required");
        MessageProperties props = new MessageProperties();
        props.setContentType(MessageProperties.CONTENT_TYPE_JSON);
        props.setMessageId(event.getId());
        props.setDeliveryMode(MessageDeliveryMode.PERSISTENT);
        Message message = new Message(event.getPayload().getBytes(StandardCharsets.UTF_8), props);
        rabbitTemplate.send(exchangeName, event.getType(), message);
    }
}