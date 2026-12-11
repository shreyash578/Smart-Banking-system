package com.northstar.banking.dto;

import java.math.BigDecimal;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record TransferRequest(
    @NotNull Long fromAccountId,
    @NotBlank @Size(max = 24) String toAccountNumber,
    @NotNull @Positive @Digits(integer = 13, fraction = 2) BigDecimal amount,
    @Size(max = 120) String description
) {}