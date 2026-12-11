package com.northstar.banking.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ResetPasswordRequest(
    @Email @NotBlank @Size(max = 190) String email,
    @NotBlank @Size(max = 128) String token,
    @NotBlank @Size(min = 12, max = 72) String newPassword
) {}