package com.flashpay.infrastructure.web.dto;

import com.flashpay.domain.model.Account;

import java.math.BigDecimal;
import java.util.UUID;

public record AccountResponse(
        UUID id,
        String ownerName,
        String currency,
        BigDecimal balance,
        long balanceMinor,
        long version) {

    public static AccountResponse from(Account account) {
        return new AccountResponse(
                account.id(),
                account.ownerName(),
                account.currency(),
                account.balance().toMajor(),
                account.balance().minorUnits(),
                account.version());
    }
}
