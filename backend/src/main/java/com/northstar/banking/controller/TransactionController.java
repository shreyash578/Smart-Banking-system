package com.northstar.banking.controller;

import java.util.List;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.northstar.banking.dto.TransactionResponse;
import com.northstar.banking.dto.TransferRequest;
import com.northstar.banking.model.AppUser;
import com.northstar.banking.service.BankingService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/transactions")
public class TransactionController {
    private final BankingService bankingService;

    public TransactionController(BankingService bankingService) {
        this.bankingService = bankingService;
    }

    @GetMapping("/recent")
    public List<TransactionResponse> recent(@AuthenticationPrincipal AppUser user) {
        return bankingService.recentFor(user);
    }

    @PostMapping("/transfer")
    public TransactionResponse transfer(@Valid @RequestBody TransferRequest request, @AuthenticationPrincipal AppUser user) {
        return bankingService.transfer(request, user);
    }
}