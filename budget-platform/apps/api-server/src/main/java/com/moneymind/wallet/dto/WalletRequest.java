package com.moneymind.wallet.dto;

import com.moneymind.wallet.entity.WalletType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record WalletRequest(
        @NotBlank @Size(max = 100) String name,
        @NotNull WalletType type,
        @NotBlank @Pattern(regexp = "^[A-Z]{3}$", message = "must be a 3-letter ISO currency code") String currency,
        BigDecimal balance,
        @Size(max = 20) String color,
        @Size(max = 50) String icon
) {}
