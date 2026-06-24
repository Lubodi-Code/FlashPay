package com.flashpay.application;

import com.flashpay.domain.model.Transfer;

/**
 * Outcome of a transfer. {@code replayed} is true when the idempotency key
 * already existed and we returned the stored transfer without moving money again.
 */
public record TransferResult(Transfer transfer, boolean replayed) {

    public static TransferResult executed(Transfer transfer) {
        return new TransferResult(transfer, false);
    }

    public static TransferResult replay(Transfer transfer) {
        return new TransferResult(transfer, true);
    }
}
