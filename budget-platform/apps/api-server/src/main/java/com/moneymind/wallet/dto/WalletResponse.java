package com.moneymind.wallet.dto;

import com.moneymind.wallet.entity.Wallet;
import com.moneymind.wallet.entity.WalletType;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record WalletResponse(
        Long id,
        String name,
        WalletType type,
        String currency,
        BigDecimal balance,
        String color,
        String icon,
        boolean archived,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
    public static WalletResponse from(Wallet wallet) {
        return new WalletResponse(
                wallet.getId(),
                wallet.getName(),
                wallet.getType(),
                wallet.getCurrency(),
                wallet.getBalance(),
                wallet.getColor(),
                wallet.getIcon(),
                wallet.isArchived(),
                wallet.getCreatedAt(),
                wallet.getUpdatedAt()
        );
    }
}
