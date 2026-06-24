package com.flashpay.application;

import com.flashpay.domain.model.Money;

import java.util.UUID;

/** Inbound request to move money. The idempotency key makes retries safe. */
public record TransferCommand(
        UUID sourceAccountId,
        UUID destinationAccountId,
        Money amount,
        String idempotencyKey) {
}
