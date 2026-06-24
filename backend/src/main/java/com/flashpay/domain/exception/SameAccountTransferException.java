package com.flashpay.domain.exception;

public class SameAccountTransferException extends DomainException {
    public SameAccountTransferException() {
        super("Source and destination accounts must differ");
    }
}
