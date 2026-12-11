package com.northstar.banking.service;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;

import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.northstar.banking.dto.AccountResponse;
import com.northstar.banking.dto.TransactionResponse;
import com.northstar.banking.dto.TransferRequest;
import com.northstar.banking.model.AppUser;
import com.northstar.banking.model.BankAccount;
import com.northstar.banking.model.BankTransaction;
import com.northstar.banking.model.Role;
import com.northstar.banking.repository.AccountRepository;
import com.northstar.banking.repository.TransactionRepository;

@Service
public class BankingService {
    private final AccountRepository accountRepository;
    private final TransactionRepository transactionRepository;

    public BankingService(AccountRepository accountRepository, TransactionRepository transactionRepository) {
        this.accountRepository = accountRepository;
        this.transactionRepository = transactionRepository;
    }

    @Transactional(readOnly = true)
    public List<AccountResponse> accountsFor(AppUser user) {
        List<BankAccount> accounts = user.getRole() == Role.ADMIN
            ? accountRepository.findAll()
            : accountRepository.findAllByOwnerIdOrderById(user.getId());
        return accounts.stream().map(BankingService::toAccountResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<TransactionResponse> recentFor(AppUser user) {
        var pageable = PageRequest.of(0, 10);
        List<BankTransaction> transactions = user.getRole() == Role.ADMIN
            ? transactionRepository.findRecent(pageable)
            : transactionRepository.findRecentForOwner(user.getId(), pageable);
        return transactions.stream().map(transaction -> toTransactionResponse(transaction, user)).toList();
    }

    @Transactional(readOnly = true)
    public List<TransactionResponse> transactionsForAccount(Long accountId, AppUser user) {
        BankAccount account = accountRepository.findById(accountId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Account not found"));
        requireOwnerOrAdmin(account, user);
        return transactionRepository.findRecentForAccount(accountId, PageRequest.of(0, 50))
            .stream().map(transaction -> toTransactionResponse(transaction, user)).toList();
    }

    @Transactional
    public TransactionResponse transfer(TransferRequest request, AppUser user) {
        BankAccount sourcePreview = accountRepository.findById(request.fromAccountId())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Source account not found"));
        requireOwner(sourcePreview, user);

        BankAccount recipientPreview = accountRepository.findByAccountNumber(request.toAccountNumber().trim())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Recipient account not found"));
        if (sourcePreview.getId().equals(recipientPreview.getId())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Choose a different recipient account");
        }

        Long firstId = Comparator.<Long>naturalOrder().compare(sourcePreview.getId(), recipientPreview.getId()) < 0
            ? sourcePreview.getId() : recipientPreview.getId();
        Long secondId = firstId.equals(sourcePreview.getId()) ? recipientPreview.getId() : sourcePreview.getId();
        BankAccount first = lockAccount(firstId);
        BankAccount second = lockAccount(secondId);
        BankAccount source = first.getId().equals(sourcePreview.getId()) ? first : second;
        BankAccount recipient = first.getId().equals(recipientPreview.getId()) ? first : second;

        requireOwner(source, user);
        BigDecimal amount = request.amount().setScale(2);
        if (source.getBalance().compareTo(amount) < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Insufficient funds");
        }

        source.setBalance(source.getBalance().subtract(amount));
        recipient.setBalance(recipient.getBalance().add(amount));
        BankTransaction transaction = transactionRepository.save(
            new BankTransaction(source, recipient, amount, normalizeDescription(request.description())));
        return toTransactionResponse(transaction, user);
    }

    private BankAccount lockAccount(Long accountId) {
        return accountRepository.findByIdForUpdate(accountId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Account not found"));
    }

    private void requireOwner(BankAccount account, AppUser user) {
        if (!account.getOwner().getId().equals(user.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You do not have access to this account");
        }
    }

    private void requireOwnerOrAdmin(BankAccount account, AppUser user) {
        if (user.getRole() != Role.ADMIN && !account.getOwner().getId().equals(user.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You do not have access to this account");
        }
    }

    private static String normalizeDescription(String description) {
        if (description == null || description.isBlank()) return "Account transfer";
        return description.trim();
    }

    public static AccountResponse toAccountResponse(BankAccount account) {
        return new AccountResponse(account.getId(), account.getAccountNumber(), account.getName(),
            account.getType().name(), account.getBalance());
    }

    public static TransactionResponse toTransactionResponse(BankTransaction transaction, AppUser user) {
        boolean outgoing = user.getRole() == Role.ADMIN
            || transaction.getFromAccount().getOwner().getId().equals(user.getId());
        String counterparty = outgoing
            ? transaction.getToAccount().getOwner().getFullName()
            : transaction.getFromAccount().getOwner().getFullName();
        return new TransactionResponse(
            transaction.getId(), transaction.getFromAccount().getId(), transaction.getToAccount().getId(),
            transaction.getDescription(), transaction.getAmount(), outgoing ? "DEBIT" : "CREDIT",
            transaction.getStatus(), transaction.getCreatedAt(), counterparty);
    }
}