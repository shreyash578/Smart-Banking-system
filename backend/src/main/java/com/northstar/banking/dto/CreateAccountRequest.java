package com.northstar.banking.dto;

import java.math.BigDecimal;

import com.northstar.banking.model.AccountType;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

public record CreateAccountRequest(
    @Email @NotBlank String customerEmail,
    @NotBlank @Size(max = 80) String name,
    @NotNull AccountType type,
    @NotNull @PositiveOrZero @Digits(integer = 13, fraction = 2) BigDecimal openingBalance
) {}