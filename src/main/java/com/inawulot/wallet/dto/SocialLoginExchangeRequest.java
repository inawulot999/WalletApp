package com.inawulot.wallet.dto;

import jakarta.validation.constraints.NotBlank;

public record SocialLoginExchangeRequest(@NotBlank String code) { }
