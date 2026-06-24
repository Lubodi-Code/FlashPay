package com.flashpay.domain.model;

import java.time.Instant;
import java.util.UUID;

/**
 * One side of a double-entry posting. Every transfer produces exactly two:
 * a DEBIT on the source account and a CREDIT on the destination. Ledger entries
 * are immutable — the balance of any account is the sum of its entries.
 */
public record LedgerEntry(
        UUID id,
        UUID transferId,
        UUID accountId,
        EntryDirection direction,
        Money amount,
        Instant createdAt) {

    public static LedgerEntry debit(UUID transferId, UUID accountId, Money amount) {
        return new LedgerEntry(UUID.randomUUID(), transferId, accountId, EntryDirection.DEBIT, amount, Instant.now());
    }

    public static LedgerEntry credit(UUID transferId, UUID accountId, Money amount) {
        return new LedgerEntry(UUID.randomUUID(), transferId, accountId, EntryDirection.CREDIT, amount, Instant.now());
    }
}
