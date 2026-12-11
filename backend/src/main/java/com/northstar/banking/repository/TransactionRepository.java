package com.northstar.banking.repository;

import java.util.List;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.northstar.banking.model.BankTransaction;

public interface TransactionRepository extends JpaRepository<BankTransaction, Long> {
    @EntityGraph(attributePaths = {"fromAccount", "fromAccount.owner", "toAccount", "toAccount.owner"})
    @Query("select transaction from BankTransaction transaction "
        + "where transaction.fromAccount.owner.id = :ownerId or transaction.toAccount.owner.id = :ownerId "
        + "order by transaction.createdAt desc")
    List<BankTransaction> findRecentForOwner(@Param("ownerId") Long ownerId, Pageable pageable);

    @EntityGraph(attributePaths = {"fromAccount", "fromAccount.owner", "toAccount", "toAccount.owner"})
    @Query("select transaction from BankTransaction transaction order by transaction.createdAt desc")
    List<BankTransaction> findRecent(Pageable pageable);

    @EntityGraph(attributePaths = {"fromAccount", "fromAccount.owner", "toAccount", "toAccount.owner"})
    @Query("select transaction from BankTransaction transaction "
        + "where transaction.fromAccount.id = :accountId or transaction.toAccount.id = :accountId "
        + "order by transaction.createdAt desc")
    List<BankTransaction> findRecentForAccount(@Param("accountId") Long accountId, Pageable pageable);
}