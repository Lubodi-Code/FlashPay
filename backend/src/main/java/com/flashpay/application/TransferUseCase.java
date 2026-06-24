package com.flashpay.application;

/** Inbound port: the single entry point for performing a transfer. */
public interface TransferUseCase {
    TransferResult transfer(TransferCommand command);
}
