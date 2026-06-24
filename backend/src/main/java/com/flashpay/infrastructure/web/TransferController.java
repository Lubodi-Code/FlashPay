package com.flashpay.infrastructure.web;

import com.flashpay.application.TransferCommand;
import com.flashpay.application.TransferResult;
import com.flashpay.application.TransferUseCase;
import com.flashpay.domain.model.Money;
import com.flashpay.domain.port.TransferRepository;
import com.flashpay.infrastructure.web.dto.TransferRequest;
import com.flashpay.infrastructure.web.dto.TransferResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/transfers")
public class TransferController {

    /** Source currency for the demo. Every account is in CRC. */
    private static final String CURRENCY = "CRC";

    private final TransferUseCase transferUseCase;
    private final TransferRepository transfers;

    public TransferController(TransferUseCase transferUseCase, TransferRepository transfers) {
        this.transferUseCase = transferUseCase;
        this.transfers = transfers;
    }

    @PostMapping
    public ResponseEntity<TransferResponse> transfer(
            @RequestHeader(name = "Idempotency-Key", required = false) String idempotencyKey,
            @Valid @RequestBody TransferRequest request) {

        // The key is supplied by the client so retries are safe. We fall back to a
        // generated one only so raw curl calls still work; real clients always send it.
        String key = (idempotencyKey == null || idempotencyKey.isBlank())
                ? UUID.randomUUID().toString()
                : idempotencyKey;

        TransferResult result = transferUseCase.transfer(new TransferCommand(
                request.sourceAccountId(),
                request.destinationAccountId(),
                Money.ofMajor(request.amount(), CURRENCY),
                key));

        // A fresh transfer is 201 Created; an idempotent replay is 200 OK.
        HttpStatus status = result.replayed() ? HttpStatus.OK : HttpStatus.CREATED;
        return ResponseEntity.status(status).body(TransferResponse.from(result));
    }

    @GetMapping
    public List<TransferResponse> history(@RequestParam(defaultValue = "25") int limit) {
        return transfers.findRecent(limit).stream()
                .map(TransferResult::executed)
                .map(TransferResponse::from)
                .toList();
    }
}
