package com.flashpay.infrastructure.persistence.adapter;

import com.flashpay.domain.model.Account;
import com.flashpay.domain.model.Money;
import com.flashpay.domain.port.AccountRepository;
import com.flashpay.infrastructure.persistence.entity.AccountEntity;
import com.flashpay.infrastructure.persistence.jpa.AccountJpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public class AccountRepositoryAdapter implements AccountRepository {

    private final AccountJpaRepository jpa;

    public AccountRepositoryAdapter(AccountJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public List<Account> findAll() {
        return jpa.findAll().stream()
                .sorted(Comparator.comparing(AccountEntity::getOwnerName))
                .map(this::toDomain)
                .toList();
    }

    @Override
    public Optional<Account> findById(UUID id) {
        return jpa.findById(id).map(this::toDomain);
    }

    @Override
    public void save(Account account) {
        // Re-fetch the managed entity so Hibernate's @Version check fires on flush.
        // The version carried by the domain object is the one we loaded; if another
        // transaction bumped it meanwhile, the UPDATE ... WHERE version = ? matches
        // zero rows and Hibernate raises an optimistic-lock failure.
        AccountEntity entity = jpa.findById(account.id())
                .orElseThrow(() -> new IllegalStateException("Account vanished: " + account.id()));
        entity.setBalanceMinor(account.balance().minorUnits());
        jpa.save(entity);
    }

    private Account toDomain(AccountEntity e) {
        return new Account(
                e.getId(),
                e.getOwnerName(),
                e.getCurrency(),
                Money.ofMinor(e.getBalanceMinor(), e.getCurrency()),
                e.getVersion());
    }
}
