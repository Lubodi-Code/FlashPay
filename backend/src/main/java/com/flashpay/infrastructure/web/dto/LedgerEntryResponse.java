package com.flashpay.infrastructure.web.dto;

import com.flashpay.domain.model.LedgerEntry;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record LedgerEntryResponse(
        UUID id,
        UUID transferId,
        UUID accountId,
        String direction,
        BigDecimal amount,
        String currency,
        Instant createdAt) {

    public static LedgerEntryResponse from(LedgerEntry e) {
        return new LedgerEntryResponse(
                e.id(), e.transferId(), e.accountId(), e.direction().name(),
                e.amount().toMajor(), e.amount().currency(), e.createdAt());
    }
}
