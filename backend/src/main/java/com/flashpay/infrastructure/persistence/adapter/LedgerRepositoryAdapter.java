package com.flashpay.infrastructure.persistence.adapter;

import com.flashpay.domain.model.LedgerEntry;
import com.flashpay.domain.model.Money;
import com.flashpay.domain.port.LedgerRepository;
import com.flashpay.infrastructure.persistence.entity.LedgerEntryEntity;
import com.flashpay.infrastructure.persistence.jpa.LedgerJpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public class LedgerRepositoryAdapter implements LedgerRepository {

    private final LedgerJpaRepository jpa;

    public LedgerRepositoryAdapter(LedgerJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public void saveAll(List<LedgerEntry> entries) {
        jpa.saveAll(entries.stream().map(this::toEntity).toList());
    }

    @Override
    public List<LedgerEntry> findByAccountId(UUID accountId) {
        return jpa.findByAccountIdOrderByCreatedAtDesc(accountId).stream()
                .map(this::toDomain)
                .toList();
    }

    private LedgerEntryEntity toEntity(LedgerEntry e) {
        return new LedgerEntryEntity(
                e.id(), e.transferId(), e.accountId(), e.direction(),
                e.amount().minorUnits(), e.amount().currency(), e.createdAt());
    }

    private LedgerEntry toDomain(LedgerEntryEntity e) {
        return new LedgerEntry(
                e.getId(), e.getTransferId(), e.getAccountId(), e.getDirection(),
                Money.ofMinor(e.getAmountMinor(), e.getCurrency()), e.getCreatedAt());
    }
}
