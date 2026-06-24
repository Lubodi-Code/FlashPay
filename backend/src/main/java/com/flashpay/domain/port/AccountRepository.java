package com.flashpay.domain.port;

import com.flashpay.domain.model.Account;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Outbound port: how the domain loads and persists accounts. */
public interface AccountRepository {

    List<Account> findAll();

    Optional<Account> findById(UUID id);

    /**
     * Persists balance changes. Throws an optimistic-lock failure if the account's
     * version changed since it was loaded — the caller is expected to retry.
     */
    void save(Account account);
}
