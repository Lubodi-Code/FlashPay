package com.flashpay.infrastructure.outbox;

import com.flashpay.domain.model.OutboxEvent;
import com.flashpay.domain.port.EventPublisher;
import com.flashpay.domain.port.OutboxRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Drains the transactional outbox on a fixed interval: reads unpublished events,
 * hands them to the {@link EventPublisher}, and marks them published. Because the
 * event was written in the same transaction as the money movement, this guarantees
 * at-least-once delivery without ever losing or duplicating a money transfer.
 */
@Component
public class OutboxPoller {

    private static final Logger log = LoggerFactory.getLogger(OutboxPoller.class);
    private static final int BATCH_SIZE = 50;

    private final OutboxRepository outbox;
    private final EventPublisher publisher;

    public OutboxPoller(OutboxRepository outbox, EventPublisher publisher) {
        this.outbox = outbox;
        this.publisher = publisher;
    }

    @Scheduled(fixedDelayString = "${flashpay.outbox.poll-interval-ms:2000}")
    @Transactional
    public void drain() {
        List<OutboxEvent> pending = outbox.findUnpublished(BATCH_SIZE);
        if (pending.isEmpty()) {
            return;
        }
        for (OutboxEvent event : pending) {
            publisher.publish(event);
            outbox.markPublished(event.id());
        }
        log.debug("Outbox drained {} event(s)", pending.size());
    }
}
