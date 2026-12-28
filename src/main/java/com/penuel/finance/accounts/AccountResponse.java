package com.penuel.finance.accounts;

import java.math.BigDecimal;
import java.time.Instant;

public record AccountResponse(
    Long id,
    String name,
    AccountType type,
    BigDecimal openingBalance,
    BigDecimal currentBalance,
    Instant createdAt
) {
    public static AccountResponse from(Account account, BigDecimal currentBalance) {
        return new AccountResponse(
            account.getId(),
            account.getName(),
            account.getType(),
            account.getOpeningBalance(),
            currentBalance,
            account.getCreatedAt());
    }
}