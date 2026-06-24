package com.flashpay.infrastructure.outbox;

import com.flashpay.domain.model.OutboxEvent;
import com.flashpay.domain.port.EventPublisher;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Default event publisher. It just logs the event — but this is exactly the seam
 * where a real broker plugs in. Swap this bean for a RabbitMQ / Kafka producer and
 * nothing else in the system changes (that's the point of the outbox pattern).
 */
@Component
public class LoggingEventPublisher implements EventPublisher {

    private static final Logger log = LoggerFactory.getLogger(LoggingEventPublisher.class);

    @Override
    public void publish(OutboxEvent event) {
        log.info("📤 Publishing {} [{}] -> {}", event.eventType(), event.aggregateId(), event.payload());
    }
}
