package com.northstar.banking.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record TransactionResponse(
    Long id,
    Long fromAccountId,
    Long toAccountId,
    String description,
    BigDecimal amount,
    String type,
    String status,
    LocalDateTime createdAt,
    String counterparty
) {}