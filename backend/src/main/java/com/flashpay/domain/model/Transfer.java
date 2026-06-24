package com.flashpay.domain.model;

import java.time.Instant;
import java.util.UUID;

/**
 * Record of a completed money movement. The {@code idempotencyKey} ties a transfer
 * to the client request that created it, so a retry returns the same transfer
 * instead of moving money twice.
 */
public record Transfer(
        UUID id,
        UUID sourceAccountId,
        UUID destinationAccountId,
        Money amount,
        TransferStatus status,
        String idempotencyKey,
        Instant createdAt) {

    public static Transfer completed(UUID sourceAccountId, UUID destinationAccountId,
                                     Money amount, String idempotencyKey) {
        return new Transfer(UUID.randomUUID(), sourceAccountId, destinationAccountId,
                amount, TransferStatus.COMPLETED, idempotencyKey, Instant.now());
    }
}
