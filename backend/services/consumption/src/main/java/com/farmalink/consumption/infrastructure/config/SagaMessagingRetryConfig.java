package com.farmalink.consumption.infrastructure.config;

import org.aopalliance.aop.Advice;
import org.springframework.amqp.rabbit.config.RetryInterceptorBuilder;
import org.springframework.amqp.rabbit.config.SimpleRabbitListenerContainerFactory;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.rabbit.retry.MessageRecoverer;
import org.springframework.amqp.rabbit.retry.RepublishMessageRecoverer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.amqp.SimpleRabbitListenerContainerFactoryConfigurer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class SagaMessagingRetryConfig {

    @Bean
    public MessageRecoverer sagaDlqMessageRecoverer(
            RabbitTemplate rabbitTemplate,
            @Value("${app.messaging.exchange:farmalink.consumption}") String exchangeName,
            @Value("${app.messaging.dlq-routing-key:consumption.saga.dlq}") String dlqRoutingKey
    ) {
        RepublishMessageRecoverer recoverer = new RepublishMessageRecoverer(rabbitTemplate, exchangeName);
        recoverer.setDeliveryMode(org.springframework.amqp.core.MessageDeliveryMode.PERSISTENT);
        recoverer.setErrorRoutingKeyPrefix("");
        return (message, cause) -> {
            message.getMessageProperties().setReceivedRoutingKey(dlqRoutingKey);
            recoverer.recover(message, cause);
        };
    }

    @Bean
    public Advice sagaExponentialRetryAdvice(MessageRecoverer sagaDlqMessageRecoverer) {
        return RetryInterceptorBuilder.stateless()
                .maxAttempts(4)
                .backOffOptions(500L, 2.0, 4000L)
                .recoverer(sagaDlqMessageRecoverer)
                .build();
    }

    @Bean(name = "sagaRetryListenerContainerFactory")
    public SimpleRabbitListenerContainerFactory sagaRetryListenerContainerFactory(
            SimpleRabbitListenerContainerFactoryConfigurer configurer,
            ConnectionFactory connectionFactory,
            Advice sagaExponentialRetryAdvice
    ) {
        SimpleRabbitListenerContainerFactory factory = new SimpleRabbitListenerContainerFactory();
        configurer.configure(factory, connectionFactory);
        factory.setAdviceChain(sagaExponentialRetryAdvice);
        factory.setAutoStartup(false);
        return factory;
    }
}