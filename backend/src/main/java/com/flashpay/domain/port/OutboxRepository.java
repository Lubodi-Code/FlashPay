package com.flashpay.domain.port;

import com.flashpay.domain.model.OutboxEvent;

import java.util.List;
import java.util.UUID;

/** Outbound port for the transactional outbox. */
public interface OutboxRepository {

    void save(OutboxEvent event);

    List<OutboxEvent> findUnpublished(int limit);

    void markPublished(UUID eventId);
}
