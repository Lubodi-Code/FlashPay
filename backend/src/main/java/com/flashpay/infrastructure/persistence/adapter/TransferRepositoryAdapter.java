package com.flashpay.infrastructure.persistence.adapter;

import com.flashpay.domain.model.Money;
import com.flashpay.domain.model.Transfer;
import com.flashpay.domain.port.TransferRepository;
import com.flashpay.infrastructure.persistence.entity.TransferEntity;
import com.flashpay.infrastructure.persistence.jpa.TransferJpaRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public class TransferRepositoryAdapter implements TransferRepository {

    private final TransferJpaRepository jpa;

    public TransferRepositoryAdapter(TransferJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public void save(Transfer transfer) {
        jpa.save(toEntity(transfer));
    }

    @Override
    public Optional<Transfer> findByIdempotencyKey(String idempotencyKey) {
        return jpa.findByIdempotencyKey(idempotencyKey).map(this::toDomain);
    }

    @Override
    public List<Transfer> findRecent(int limit) {
        return jpa.findAllByOrderByCreatedAtDesc(PageRequest.of(0, limit)).stream()
                .map(this::toDomain)
                .toList();
    }

    @Override
    public Optional<Transfer> findById(UUID id) {
        return jpa.findById(id).map(this::toDomain);
    }

    private TransferEntity toEntity(Transfer t) {
        return new TransferEntity(
                t.id(), t.sourceAccountId(), t.destinationAccountId(),
                t.amount().minorUnits(), t.amount().currency(),
                t.status(), t.idempotencyKey(), t.createdAt());
    }

    private Transfer toDomain(TransferEntity e) {
        return new Transfer(
                e.getId(), e.getSourceAccountId(), e.getDestinationAccountId(),
                Money.ofMinor(e.getAmountMinor(), e.getCurrency()),
                e.getStatus(), e.getIdempotencyKey(), e.getCreatedAt());
    }
}
