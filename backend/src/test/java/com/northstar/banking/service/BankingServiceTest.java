package com.northstar.banking.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import com.northstar.banking.dto.TransferRequest;
import com.northstar.banking.model.AppUser;
import com.northstar.banking.model.BankAccount;
import com.northstar.banking.model.BankTransaction;
import com.northstar.banking.model.Role;
import com.northstar.banking.repository.AccountRepository;
import com.northstar.banking.repository.TransactionRepository;

class BankingServiceTest {
    private AccountRepository accounts;
    private TransactionRepository transactions;
    private BankingService service;
    private AppUser owner;
    private BankAccount source;
    private BankAccount recipient;

    @BeforeEach
    void setUp() {
        accounts = mock(AccountRepository.class);
        transactions = mock(TransactionRepository.class);
        service = new BankingService(accounts, transactions);
        owner = mock(AppUser.class);
        when(owner.getId()).thenReturn(7L);
        when(owner.getRole()).thenReturn(Role.CUSTOMER);
        when(owner.getFullName()).thenReturn("Alex Morgan");

        AppUser recipientOwner = mock(AppUser.class);
        when(recipientOwner.getId()).thenReturn(9L);
        when(recipientOwner.getFullName()).thenReturn("Taylor Reed");
        source = mock(BankAccount.class);
        recipient = mock(BankAccount.class);
        when(source.getId()).thenReturn(1L);
        when(source.getOwner()).thenReturn(owner);
        when(source.getBalance()).thenReturn(new BigDecimal("100.00"));
        when(recipient.getId()).thenReturn(2L);
        when(recipient.getOwner()).thenReturn(recipientOwner);
        when(recipient.getBalance()).thenReturn(new BigDecimal("20.00"));
    }

    @Test
    void transferDebitsAndCreditsTheAccounts() {
        arrangeLockedAccounts();
        when(transactions.save(any(BankTransaction.class))).thenAnswer(invocation -> invocation.getArgument(0));

        var result = service.transfer(new TransferRequest(1L, "recipient-200", new BigDecimal("35.50"), "Rent"), owner);

        verify(source).setBalance(new BigDecimal("64.50"));
        verify(recipient).setBalance(new BigDecimal("55.50"));
        assertEquals("DEBIT", result.type());
        assertEquals(new BigDecimal("35.50"), result.amount());
        assertEquals("Taylor Reed", result.counterparty());
    }

    @Test
    void transferRejectsInsufficientFundsWithoutChangingBalances() {
        arrangeLockedAccounts();

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
            () -> service.transfer(new TransferRequest(1L, "recipient-200", new BigDecimal("100.01"), null), owner));

        assertEquals(400, error.getStatusCode().value());
        verify(source, never()).setBalance(any());
        verify(recipient, never()).setBalance(any());
        verify(transactions, never()).save(any());
    }

    @Test
    void transferRejectsAnAccountOwnedByAnotherCustomer() {
        AppUser otherOwner = mock(AppUser.class);
        when(otherOwner.getId()).thenReturn(11L);
        when(source.getOwner()).thenReturn(otherOwner);
        when(accounts.findById(1L)).thenReturn(Optional.of(source));

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
            () -> service.transfer(new TransferRequest(1L, "recipient-200", BigDecimal.ONE, null), owner));

        assertEquals(403, error.getStatusCode().value());
        verify(accounts, never()).findByAccountNumber("recipient-200");
    }

    private void arrangeLockedAccounts() {
        when(accounts.findById(1L)).thenReturn(Optional.of(source));
        when(accounts.findByAccountNumber("recipient-200")).thenReturn(Optional.of(recipient));
        when(accounts.findByIdForUpdate(1L)).thenReturn(Optional.of(source));
        when(accounts.findByIdForUpdate(2L)).thenReturn(Optional.of(recipient));
    }
}