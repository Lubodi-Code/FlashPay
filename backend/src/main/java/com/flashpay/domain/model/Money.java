package com.flashpay.domain.model;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

/**
 * Value object for money. Stored internally as minor units (e.g. céntimos)
 * to avoid floating-point rounding errors — never use double for money.
 */
public final class Money {

    private final long minorUnits;
    private final String currency;

    private Money(long minorUnits, String currency) {
        if (minorUnits < 0) {
            throw new IllegalArgumentException("Money cannot be negative");
        }
        this.minorUnits = minorUnits;
        this.currency = Objects.requireNonNull(currency, "currency");
    }

    public static Money ofMinor(long minorUnits, String currency) {
        return new Money(minorUnits, currency);
    }

    /** Build from a major-unit decimal amount (e.g. 1500.50 CRC -> 150050). */
    public static Money ofMajor(BigDecimal amount, String currency) {
        long minor = amount.movePointRight(2).setScale(0, RoundingMode.HALF_EVEN).longValueExact();
        return new Money(minor, currency);
    }

    public long minorUnits() {
        return minorUnits;
    }

    public String currency() {
        return currency;
    }

    public BigDecimal toMajor() {
        return BigDecimal.valueOf(minorUnits).movePointLeft(2);
    }

    public boolean isPositive() {
        return minorUnits > 0;
    }

    public boolean isGreaterThan(Money other) {
        requireSameCurrency(other);
        return this.minorUnits > other.minorUnits;
    }

    public Money plus(Money other) {
        requireSameCurrency(other);
        return new Money(this.minorUnits + other.minorUnits, currency);
    }

    public Money minus(Money other) {
        requireSameCurrency(other);
        return new Money(this.minorUnits - other.minorUnits, currency);
    }

    private void requireSameCurrency(Money other) {
        if (!this.currency.equals(other.currency)) {
            throw new IllegalArgumentException(
                    "Currency mismatch: %s vs %s".formatted(this.currency, other.currency));
        }
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Money money)) return false;
        return minorUnits == money.minorUnits && currency.equals(money.currency);
    }

    @Override
    public int hashCode() {
        return Objects.hash(minorUnits, currency);
    }

    @Override
    public String toString() {
        return toMajor().toPlainString() + " " + currency;
    }
}
