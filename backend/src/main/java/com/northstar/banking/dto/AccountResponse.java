package com.northstar.banking.dto;

import java.math.BigDecimal;

public record AccountResponse(Long id, String accountNumber, String name, String type, BigDecimal balance) {}