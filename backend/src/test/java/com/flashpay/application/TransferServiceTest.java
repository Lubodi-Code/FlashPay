package com.flashpay.application;

import com.flashpay.domain.exception.InsufficientFundsException;
import com.flashpay.domain.exception.SameAccountTransferException;
import com.flashpay.domain.model.Account;
import com.flashpay.domain.model.EntryDirection;
import com.flashpay.domain.model.LedgerEntry;
import com.flashpay.domain.model.Money;
import com.flashpay.domain.model.OutboxEvent;
import com.flashpay.domain.model.Transfer;
import com.flashpay.domain.port.AccountRepository;
import com.flashpay.domain.port.LedgerRepository;
import com.flashpay.domain.port.OutboxRepository;
import com.flashpay.domain.port.TransferRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Verifies the four properties the ficha técnica sells: double-entry balance,
 * idempotency, fund safety, and an outbox event written with the money.
 */
class TransferServiceTest {

    private static final UUID ANA = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final UUID BRUNO = UUID.fromString("22222222-2222-2222-2222-222222222222");

    private InMemoryAccounts accounts;
    private InMemoryLedger ledger;
    private InMemoryTransfers transfers;
    private InMemoryOutbox outbox;
    private TransferService service;

    @BeforeEach
    void setUp() {
        accounts = new InMemoryAccounts();
        accounts.seed(new Account(ANA, "Ana", "CRC", Money.ofMinor(100_000, "CRC"), 0));
        accounts.seed(new Account(BRUNO, "Bruno", "CRC", Money.ofMinor(0, "CRC"), 0));
        ledger = new InMemoryLedger();
        transfers = new InMemoryTransfers();
        outbox = new InMemoryOutbox();
        TransferExecutor executor = new TransferExecutor(accounts, ledger, transfers, outbox,
                t -> "{\"transferId\":\"" + t.id() + "\"}");
        service = new TransferService(executor);
    }

    @Test
    void movesMoneyWithBalancedDoubleEntry() {
        var result = service.transfer(new TransferCommand(ANA, BRUNO, Money.ofMinor(30_000, "CRC"), "key-1"));

        assertThat(result.replayed()).isFalse();
        assertThat(accounts.byId(ANA).balance().minorUnits()).isEqualTo(70_000);
        assertThat(accounts.byId(BRUNO).balance().minorUnits()).isEqualTo(30_000);

        // Exactly one debit and one credit, of the same amount.
        assertThat(ledger.entries).hasSize(2);
        long debits = ledger.entries.stream().filter(e -> e.direction() == EntryDirection.DEBIT)
                .mapToLong(e -> e.amount().minorUnits()).sum();
        long credits = ledger.entries.stream().filter(e -> e.direction() == EntryDirection.CREDIT)
                .mapToLong(e -> e.amount().minorUnits()).sum();
        assertThat(debits).isEqualTo(credits).isEqualTo(30_000);
    }

    @Test
    void writesAnOutboxEventInTheSameOperation() {
        service.transfer(new TransferCommand(ANA, BRUNO, Money.ofMinor(10_000, "CRC"), "key-1"));

        assertThat(outbox.events).hasSize(1);
        assertThat(outbox.events.get(0).eventType()).isEqualTo("TransferCompleted");
        assertThat(outbox.events.get(0).published()).isFalse();
    }

    @Test
    void replaysSameKeyWithoutMovingMoneyTwice() {
        var first = service.transfer(new TransferCommand(ANA, BRUNO, Money.ofMinor(40_000, "CRC"), "dup"));
        var second = service.transfer(new TransferCommand(ANA, BRUNO, Money.ofMinor(40_000, "CRC"), "dup"));

        assertThat(first.replayed()).isFalse();
        assertThat(second.replayed()).isTrue();
        assertThat(second.transfer().id()).isEqualTo(first.transfer().id());
        // Money moved exactly once.
        assertThat(accounts.byId(ANA).balance().minorUnits()).isEqualTo(60_000);
        assertThat(ledger.entries).hasSize(2);
    }

    @Test
    void rejectsTransferWithInsufficientFunds() {
        assertThatThrownBy(() ->
                service.transfer(new TransferCommand(ANA, BRUNO, Money.ofMinor(100_001, "CRC"), "k")))
                .isInstanceOf(InsufficientFundsException.class);
        assertThat(accounts.byId(ANA).balance().minorUnits()).isEqualTo(100_000);
        assertThat(ledger.entries).isEmpty();
    }

    @Test
    void rejectsTransferToSelf() {
        assertThatThrownBy(() ->
                service.transfer(new TransferCommand(ANA, ANA, Money.ofMinor(1_000, "CRC"), "k")))
                .isInstanceOf(SameAccountTransferException.class);
    }

    // --- In-memory port fakes -------------------------------------------------

    static class InMemoryAccounts implements AccountRepository {
        final Map<UUID, Account> store = new HashMap<>();

        void seed(Account a) {
            store.put(a.id(), a);
        }

        Account byId(UUID id) {
            return store.get(id);
        }

        @Override
        public List<Account> findAll() {
            return new ArrayList<>(store.values());
        }

        @Override
        public Optional<Account> findById(UUID id) {
            Account a = store.get(id);
            return a == null ? Optional.empty()
                    : Optional.of(new Account(a.id(), a.ownerName(), a.currency(), a.balance(), a.version()));
        }

        @Override
        public void save(Account account) {
            store.put(account.id(), account);
        }
    }

    static class InMemoryLedger implements LedgerRepository {
        final List<LedgerEntry> entries = new ArrayList<>();

        @Override
        public void saveAll(List<LedgerEntry> e) {
            entries.addAll(e);
        }

        @Override
        public List<LedgerEntry> findByAccountId(UUID accountId) {
            return entries.stream().filter(x -> x.accountId().equals(accountId)).toList();
        }
    }

    static class InMemoryTransfers implements TransferRepository {
        final Map<String, Transfer> byKey = new HashMap<>();
        final Map<UUID, Transfer> byId = new HashMap<>();

        @Override
        public void save(Transfer t) {
            byKey.put(t.idempotencyKey(), t);
            byId.put(t.id(), t);
        }

        @Override
        public Optional<Transfer> findByIdempotencyKey(String key) {
            return Optional.ofNullable(byKey.get(key));
        }

        @Override
        public List<Transfer> findRecent(int limit) {
            return new ArrayList<>(byId.values());
        }

        @Override
        public Optional<Transfer> findById(UUID id) {
            return Optional.ofNullable(byId.get(id));
        }
    }

    static class InMemoryOutbox implements OutboxRepository {
        final List<OutboxEvent> events = new ArrayList<>();

        @Override
        public void save(OutboxEvent event) {
            events.add(event);
        }

        @Override
        public List<OutboxEvent> findUnpublished(int limit) {
            return events.stream().filter(e -> !e.published()).toList();
        }

        @Override
        public void markPublished(UUID eventId) {
        }
    }
}
