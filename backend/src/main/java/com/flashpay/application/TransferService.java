package com.flashpay.application;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.stereotype.Service;

/**
 * Application service implementing the transfer use case. Its job is concurrency:
 * it runs {@link TransferExecutor#execute} and retries on optimistic-lock conflicts,
 * which is the expected (not exceptional) outcome when two transfers race on the
 * same account.
 */
@Service
public class TransferService implements TransferUseCase {

    private static final int MAX_ATTEMPTS = 5;

    private final TransferExecutor executor;

    public TransferService(TransferExecutor executor) {
        this.executor = executor;
    }

    @Override
    public TransferResult transfer(TransferCommand command) {
        ObjectOptimisticLockingFailureException lastConflict = null;
        for (int attempt = 1; attempt <= MAX_ATTEMPTS; attempt++) {
            try {
                return executor.execute(command);
            } catch (ObjectOptimisticLockingFailureException conflict) {
                // Another transfer changed an account's version first. Reload and retry.
                lastConflict = conflict;
            } catch (DataIntegrityViolationException raceOnKey) {
                // Two concurrent requests shared an idempotency key; the loser hits
                // the unique constraint. Re-running now returns the stored transfer.
                return executor.execute(command);
            }
        }
        throw new ConcurrentTransferException(MAX_ATTEMPTS, lastConflict);
    }
}
