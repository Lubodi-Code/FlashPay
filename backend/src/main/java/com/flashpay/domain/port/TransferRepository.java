package com.flashpay.domain.port;

import com.flashpay.domain.model.Transfer;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Outbound port for transfer records. */
public interface TransferRepository {

    void save(Transfer transfer);

    Optional<Transfer> findByIdempotencyKey(String idempotencyKey);

    List<Transfer> findRecent(int limit);

    Optional<Transfer> findById(UUID id);
}
