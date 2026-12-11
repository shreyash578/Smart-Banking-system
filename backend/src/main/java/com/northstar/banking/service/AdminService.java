package com.northstar.banking.service;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.northstar.banking.dto.AccountResponse;
import com.northstar.banking.dto.UserResponse;
import com.northstar.banking.model.AccountType;
import com.northstar.banking.model.AppUser;
import com.northstar.banking.model.BankAccount;
import com.northstar.banking.model.Role;
import com.northstar.banking.repository.AccountRepository;
import com.northstar.banking.repository.TransactionRepository;
import com.northstar.banking.repository.UserRepository;

@Service
public class AdminService {
    private final UserRepository userRepository;
    private final AccountRepository accountRepository;
    private final TransactionRepository transactionRepository;
    private final PasswordEncoder passwordEncoder;

    public AdminService(UserRepository userRepository, AccountRepository accountRepository,
        TransactionRepository transactionRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.accountRepository = accountRepository;
        this.transactionRepository = transactionRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public List<UserResponse> customers() {
        return userRepository.findAllByRole(Role.CUSTOMER).stream()
            .map(user -> new UserResponse(user.getId(), user.getFullName(), user.getEmail(), user.getRole().name()))
            .toList();
    }

    @Transactional
    public UserResponse createCustomer(String name, String email, String password) {
        String normalizedEmail = email.trim().toLowerCase();
        if (userRepository.existsByEmail(normalizedEmail)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "A customer with this email already exists");
        }
        AppUser customer = userRepository.save(new AppUser(name.trim(), normalizedEmail,
            passwordEncoder.encode(password), Role.CUSTOMER));
        return new UserResponse(customer.getId(), customer.getFullName(), customer.getEmail(), customer.getRole().name());
    }

    @Transactional
    public AccountResponse createAccount(String email, String name, AccountType type, BigDecimal openingBalance) {
        AppUser owner = userRepository.findByEmail(email.trim().toLowerCase())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Customer not found"));
        if (owner.getRole() != Role.CUSTOMER) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Accounts can only be assigned to customers");
        }
        String accountNumber;
        do {
            accountNumber = UUID.randomUUID().toString().replace("-", "").substring(0, 12).toUpperCase();
        } while (accountRepository.existsByAccountNumber(accountNumber));
        BankAccount account = accountRepository.save(
            new BankAccount(accountNumber, name.trim(), type, openingBalance.setScale(2), owner));
        return BankingService.toAccountResponse(account);
    }

    @Transactional(readOnly = true)
    public AdminSummary summary() {
        BigDecimal deposits = accountRepository.sumBalances();
        return new AdminSummary(userRepository.findAllByRole(Role.CUSTOMER).size(),
            accountRepository.count(), transactionRepository.count(), deposits);
    }

    public record AdminSummary(long customers, long accounts, long transactions, BigDecimal totalDeposits) {}
}
