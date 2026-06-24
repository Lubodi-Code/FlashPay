package com.flashpay.infrastructure.persistence.jpa;

import com.flashpay.infrastructure.persistence.entity.TransferEntity;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface TransferJpaRepository extends JpaRepository<TransferEntity, UUID> {
    Optional<TransferEntity> findByIdempotencyKey(String idempotencyKey);

    List<TransferEntity> findAllByOrderByCreatedAtDesc(Pageable pageable);
}
