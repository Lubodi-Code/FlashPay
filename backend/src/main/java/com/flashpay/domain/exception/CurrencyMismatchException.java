package com.flashpay.domain.exception;

public class CurrencyMismatchException extends DomainException {
    public CurrencyMismatchException(String expected, String actual) {
        super("Currency mismatch: expected %s but got %s".formatted(expected, actual));
    }
}
