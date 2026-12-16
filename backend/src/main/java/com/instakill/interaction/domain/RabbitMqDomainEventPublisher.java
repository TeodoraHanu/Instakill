package com.instakill.interaction.domain;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

@Component
@Primary
public class RabbitMqDomainEventPublisher implements DomainEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(RabbitMqDomainEventPublisher.class);

    private final RabbitTemplate rabbitTemplate;
    private final ObjectMapper objectMapper;
    private final String queueName;

    public RabbitMqDomainEventPublisher(
            RabbitTemplate rabbitTemplate,
            ObjectMapper objectMapper,
            @Value("${rabbitmq.queue.like-events:like_events}") String queueName) {
        this.rabbitTemplate = rabbitTemplate;
        this.objectMapper = objectMapper;
        this.queueName = queueName;
    }

    @Bean
    public Queue likeEventsQueue() {
        return new Queue(queueName, true);
    }

    @Override
    public void publish(Object event) {
        if (event instanceof LikeCreatedEvent likeEvent) {
            try {
                String jsonPayload = objectMapper.writeValueAsString(likeEvent);
                rabbitTemplate.convertAndSend(queueName, jsonPayload);
                log.info("Published LikeCreatedEvent to queue '{}': {}", queueName, jsonPayload);
            } catch (Exception e) {
                log.error("Failed to publish LikeCreatedEvent to RabbitMQ (continuing without blocking): {}", e.getMessage());
            }
        }
    }
}