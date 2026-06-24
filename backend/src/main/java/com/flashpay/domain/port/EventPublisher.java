package com.flashpay.domain.port;

import com.flashpay.domain.model.OutboxEvent;

/**
 * Outbound port for publishing domain events. The default adapter just logs;
 * in production this is where a RabbitMQ / Kafka producer plugs in.
 */
public interface EventPublisher {
    void publish(OutboxEvent event);
}
