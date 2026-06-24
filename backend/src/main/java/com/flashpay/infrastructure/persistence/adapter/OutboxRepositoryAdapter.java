package com.flashpay.infrastructure.persistence.adapter;

import com.flashpay.domain.model.OutboxEvent;
import com.flashpay.domain.port.OutboxRepository;
import com.flashpay.infrastructure.persistence.entity.OutboxEventEntity;
import com.flashpay.infrastructure.persistence.jpa.OutboxJpaRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Repository
public class OutboxRepositoryAdapter implements OutboxRepository {

    private final OutboxJpaRepository jpa;

    public OutboxRepositoryAdapter(OutboxJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public void save(OutboxEvent event) {
        jpa.save(new OutboxEventEntity(
                event.id(), event.aggregateType(), event.aggregateId(), event.eventType(),
                event.payload(), event.published(), event.createdAt(), event.publishedAt()));
    }

    @Override
    public List<OutboxEvent> findUnpublished(int limit) {
        return jpa.findByPublishedFalseOrderByCreatedAtAsc(PageRequest.of(0, limit)).stream()
                .map(this::toDomain)
                .toList();
    }

    @Override
    public void markPublished(UUID eventId) {
        jpa.findById(eventId).ifPresent(e -> jpa.save(new OutboxEventEntity(
                e.getId(), e.getAggregateType(), e.getAggregateId(), e.getEventType(),
                e.getPayload(), true, e.getCreatedAt(), Instant.now())));
    }

    private OutboxEvent toDomain(OutboxEventEntity e) {
        return new OutboxEvent(
                e.getId(), e.getAggregateType(), e.getAggregateId(), e.getEventType(),
                e.getPayload(), e.isPublished(), e.getCreatedAt(), e.getPublishedAt());
    }
}
