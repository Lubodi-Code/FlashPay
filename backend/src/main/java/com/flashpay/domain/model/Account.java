package com.flashpay.domain.model;

import com.flashpay.domain.exception.CurrencyMismatchException;
import com.flashpay.domain.exception.InsufficientFundsException;

import java.util.UUID;

/**
 * Aggregate root for an account. The balance is never edited directly from the
 * outside — it only changes through {@link #debit} / {@link #credit}, which mirror
 * the ledger entries. {@code version} backs optimistic locking: two concurrent
 * transfers on the same account cannot both win.
 */
public class Account {

    private final UUID id;
    private final String ownerName;
    private final String currency;
    private Money balance;
    private long version;

    public Account(UUID id, String ownerName, String currency, Money balance, long version) {
        this.id = id;
        this.ownerName = ownerName;
        this.currency = currency;
        this.balance = balance;
        this.version = version;
    }

    public void debit(Money amount) {
        requireSameCurrency(amount);
        if (!balance.isGreaterThan(amount) && !balance.equals(amount)) {
            throw new InsufficientFundsException(id, balance, amount);
        }
        this.balance = balance.minus(amount);
    }

    public void credit(Money amount) {
        requireSameCurrency(amount);
        this.balance = balance.plus(amount);
    }

    private void requireSameCurrency(Money amount) {
        if (!currency.equals(amount.currency())) {
            throw new CurrencyMismatchException(currency, amount.currency());
        }
    }

    public UUID id() {
        return id;
    }

    public String ownerName() {
        return ownerName;
    }

    public String currency() {
        return currency;
    }

    public Money balance() {
        return balance;
    }

    public long version() {
        return version;
    }
}
