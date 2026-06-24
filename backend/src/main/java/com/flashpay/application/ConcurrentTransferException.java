package com.flashpay.application;

/** Thrown when a transfer keeps losing the optimistic-lock race after all retries. */
public class ConcurrentTransferException extends RuntimeException {
    public ConcurrentTransferException(int attempts, Throwable cause) {
        super("Transfer failed after " + attempts + " attempts due to concurrent updates", cause);
    }
}
