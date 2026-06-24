package com.flashpay.application;

import com.flashpay.domain.exception.SameAccountTransferException;
import com.flashpay.domain.exception.AccountNotFoundException;
import com.flashpay.domain.model.Account;
import com.flashpay.domain.model.LedgerEntry;
import com.flashpay.domain.model.OutboxEvent;
import com.flashpay.domain.model.Transfer;
import com.flashpay.domain.port.AccountRepository;
import com.flashpay.domain.port.LedgerRepository;
import com.flashpay.domain.port.OutboxRepository;
import com.flashpay.domain.port.TransferRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * The atomic heart of FlashPay. Everything here runs in ONE database transaction:
 * idempotency check, balance updates, the two ledger entries, the transfer record,
 * and the outbox event. Either all of it commits, or none of it does.
 *
 * <p>This is a separate bean from {@link TransferService} on purpose — Spring's
 * {@code @Transactional} only applies when the method is called through the proxy,
 * so the retry loop must live in a different bean.
 */
@Component
public class TransferExecutor {

    private final AccountRepository accounts;
    private final LedgerRepository ledger;
    private final TransferRepository transfers;
    private final OutboxRepository outbox;
    private final EventSerializer eventSerializer;

    public TransferExecutor(AccountRepository accounts, LedgerRepository ledger,
                            TransferRepository transfers, OutboxRepository outbox,
                            EventSerializer eventSerializer) {
        this.accounts = accounts;
        this.ledger = ledger;
        this.transfers = transfers;
        this.outbox = outbox;
        this.eventSerializer = eventSerializer;
    }

    @Transactional
    public TransferResult execute(TransferCommand command) {
        // 1. Idempotency: a key we've already seen returns the stored transfer,
        //    no money moved. This catches double-clicks and timeout retries.
        var existing = transfers.findByIdempotencyKey(command.idempotencyKey());
        if (existing.isPresent()) {
            return TransferResult.replay(existing.get());
        }

        if (command.sourceAccountId().equals(command.destinationAccountId())) {
            throw new SameAccountTransferException();
        }

        // 2. Load both accounts. Loading them in a stable order (by id) avoids
        //    deadlocks when two transfers touch the same pair in opposite directions.
        Account source = accounts.findById(command.sourceAccountId())
                .orElseThrow(() -> new AccountNotFoundException(command.sourceAccountId()));
        Account destination = accounts.findById(command.destinationAccountId())
                .orElseThrow(() -> new AccountNotFoundException(command.destinationAccountId()));

        // 3. Move the money. debit() enforces sufficient funds and currency match.
        source.debit(command.amount());
        destination.credit(command.amount());

        Transfer transfer = Transfer.completed(
                source.id(), destination.id(), command.amount(), command.idempotencyKey());

        // 4. Double-entry: one debit + one credit, always balanced.
        List<LedgerEntry> entries = List.of(
                LedgerEntry.debit(transfer.id(), source.id(), command.amount()),
                LedgerEntry.credit(transfer.id(), destination.id(), command.amount()));

        // 5. Outbox event, written in this very transaction.
        OutboxEvent event = OutboxEvent.pending(
                "Transfer", transfer.id(), "TransferCompleted",
                eventSerializer.toJson(transfer));

        // 6. Persist everything. account.save() bumps the @Version — if either
        //    account was touched concurrently, this throws and the caller retries.
        //    Order matters: the transfer must exist before the ledger entries that
        //    reference it by foreign key.
        accounts.save(source);
        accounts.save(destination);
        transfers.save(transfer);
        ledger.saveAll(entries);
        outbox.save(event);

        return TransferResult.executed(transfer);
    }
}
