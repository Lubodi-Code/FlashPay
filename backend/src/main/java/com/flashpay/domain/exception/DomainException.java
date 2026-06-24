package com.flashpay.domain.exception;

/** Base type for business-rule violations originating in the domain. */
public abstract class DomainException extends RuntimeException {
    protected DomainException(String message) {
        super(message);
    }
}
