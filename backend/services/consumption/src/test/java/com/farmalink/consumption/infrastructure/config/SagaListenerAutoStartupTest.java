package com.farmalink.consumption.infrastructure.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

import org.aopalliance.aop.Advice;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.amqp.rabbit.config.SimpleRabbitListenerContainerFactory;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.config.SimpleRabbitListenerEndpoint;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.autoconfigure.amqp.RabbitAutoConfiguration;
import org.springframework.boot.autoconfigure.amqp.SimpleRabbitListenerContainerFactoryConfigurer;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

class SagaListenerAutoStartupTest {

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void sagaListenersFollowConfiguredAutoStartup(boolean autoStartup) {
        new ApplicationContextRunner()
                .withConfiguration(AutoConfigurations.of(RabbitAutoConfiguration.class))
                .withPropertyValues("spring.rabbitmq.listener.simple.auto-startup=" + autoStartup)
                .run(context -> {
                    SimpleRabbitListenerContainerFactory factory = new SagaMessagingRetryConfig()
                            .sagaRetryListenerContainerFactory(
                                    context.getBean(SimpleRabbitListenerContainerFactoryConfigurer.class),
                                    mock(ConnectionFactory.class),
                                    mock(Advice.class));
                    SimpleRabbitListenerEndpoint endpoint = new SimpleRabbitListenerEndpoint();
                    endpoint.setId("probe");
                    endpoint.setQueueNames("probe.q");
                    endpoint.setMessageListener(message -> { });

                    assertThat(factory.createListenerContainer(endpoint).isAutoStartup())
                            .isEqualTo(autoStartup);
                });
    }
}
