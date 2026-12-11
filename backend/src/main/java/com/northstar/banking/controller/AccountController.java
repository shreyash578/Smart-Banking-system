package com.northstar.banking.controller;

import java.util.List;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.northstar.banking.dto.AccountResponse;
import com.northstar.banking.dto.TransactionResponse;
import com.northstar.banking.model.AppUser;
import com.northstar.banking.service.BankingService;

@RestController
@RequestMapping("/api/accounts")
public class AccountController {
    private final BankingService bankingService;

    public AccountController(BankingService bankingService) {
        this.bankingService = bankingService;
    }

    @GetMapping
    public List<AccountResponse> accounts(@AuthenticationPrincipal AppUser user) {
        return bankingService.accountsFor(user);
    }

    @GetMapping("/{accountId}/transactions")
    public List<TransactionResponse> transactions(@PathVariable Long accountId, @AuthenticationPrincipal AppUser user) {
        return bankingService.transactionsForAccount(accountId, user);
    }
}