package com.northstar.banking.repository;

import java.util.List;
import java.util.Optional;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.northstar.banking.model.BankAccount;

public interface AccountRepository extends JpaRepository<BankAccount, Long> {
    List<BankAccount> findAllByOwnerIdOrderById(Long ownerId);
    Optional<BankAccount> findByAccountNumber(String accountNumber);
    boolean existsByAccountNumber(String accountNumber);

    @Query("select coalesce(sum(account.balance), 0) from BankAccount account")
    java.math.BigDecimal sumBalances();

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select account from BankAccount account where account.id = :id")
    Optional<BankAccount> findByIdForUpdate(@Param("id") Long id);
}
