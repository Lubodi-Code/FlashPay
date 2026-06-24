package com.flashpay.domain.port;

import com.flashpay.domain.model.LedgerEntry;

import java.util.List;
import java.util.UUID;

/** Outbound port for the immutable ledger. */
public interface LedgerRepository {

    void saveAll(List<LedgerEntry> entries);

    List<LedgerEntry> findByAccountId(UUID accountId);
}
