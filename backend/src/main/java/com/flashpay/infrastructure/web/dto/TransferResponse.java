package com.flashpay.infrastructure.web.dto;

import com.flashpay.application.TransferResult;
import com.flashpay.domain.model.Transfer;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record TransferResponse(
        UUID id,
        UUID sourceAccountId,
        UUID destinationAccountId,
        BigDecimal amount,
        String currency,
        String status,
        boolean replayed,
        Instant createdAt) {

    public static TransferResponse from(TransferResult result) {
        Transfer t = result.transfer();
        return new TransferResponse(
                t.id(), t.sourceAccountId(), t.destinationAccountId(),
                t.amount().toMajor(), t.amount().currency(), t.status().name(),
                result.replayed(), t.createdAt());
    }
}
