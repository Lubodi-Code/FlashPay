package com.flashpay.infrastructure.web;

import com.flashpay.domain.exception.AccountNotFoundException;
import com.flashpay.domain.port.AccountRepository;
import com.flashpay.domain.port.LedgerRepository;
import com.flashpay.infrastructure.web.dto.AccountResponse;
import com.flashpay.infrastructure.web.dto.LedgerEntryResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/accounts")
public class AccountController {

    private final AccountRepository accounts;
    private final LedgerRepository ledger;

    public AccountController(AccountRepository accounts, LedgerRepository ledger) {
        this.accounts = accounts;
        this.ledger = ledger;
    }

    @GetMapping
    public List<AccountResponse> list() {
        return accounts.findAll().stream().map(AccountResponse::from).toList();
    }

    @GetMapping("/{id}")
    public AccountResponse get(@PathVariable UUID id) {
        return accounts.findById(id)
                .map(AccountResponse::from)
                .orElseThrow(() -> new AccountNotFoundException(id));
    }

    @GetMapping("/{id}/ledger")
    public List<LedgerEntryResponse> ledger(@PathVariable UUID id) {
        accounts.findById(id).orElseThrow(() -> new AccountNotFoundException(id));
        return ledger.findByAccountId(id).stream().map(LedgerEntryResponse::from).toList();
    }
}
