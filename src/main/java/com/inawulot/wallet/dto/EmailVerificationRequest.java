package com.inawulot.wallet.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record EmailVerificationRequest(
        @Email @NotBlank String email,
        @NotBlank @Pattern(regexp = "[0-9]{6}") String code
) { }
