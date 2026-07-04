package com.moneymind.report.dto;

import java.math.BigDecimal;

public record WalletActivity(
        String walletName,
        BigDecimal inflow,
        BigDecimal outflow,
        BigDecimal net
) {}
