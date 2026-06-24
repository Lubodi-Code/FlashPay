package com.flashpay.domain.exception;

import com.flashpay.domain.model.Money;

import java.util.UUID;

public class InsufficientFundsException extends DomainException {
    public InsufficientFundsException(UUID accountId, Money balance, Money requested) {
        super("Account %s has insufficient funds: balance %s, requested %s"
                .formatted(accountId, balance, requested));
    }
}
