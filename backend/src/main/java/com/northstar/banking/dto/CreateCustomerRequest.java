package com.northstar.banking.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateCustomerRequest(
    @NotBlank @Size(max = 120) String name,
    @Email @NotBlank @Size(max = 190) String email,
    @NotBlank @Size(min = 12, max = 72) String password
) {}