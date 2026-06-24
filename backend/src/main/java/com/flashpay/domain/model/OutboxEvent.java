package com.flashpay.domain.model;

import java.time.Instant;
import java.util.UUID;

/**
 * Transactional outbox record. The event is written in the SAME database
 * transaction as the money movement, guaranteeing that "money moved" and
 * "event exists" are atomic. A poller publishes it to a broker afterwards.
 */
public record OutboxEvent(
        UUID id,
        String aggregateType,
        UUID aggregateId,
        String eventType,
        String payload,
        boolean published,
        Instant createdAt,
        Instant publishedAt) {

    public static OutboxEvent pending(String aggregateType, UUID aggregateId,
                                      String eventType, String payload) {
        return new OutboxEvent(UUID.randomUUID(), aggregateType, aggregateId, eventType,
                payload, false, Instant.now(), null);
    }
}
