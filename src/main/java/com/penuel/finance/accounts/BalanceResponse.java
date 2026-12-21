package com.penuel.finance.accounts;

import java.Math.BigDecimal;
import java.time.Instant;

public record BalanceResponse(Long accountId, BigDecimal openingBalance, BigDecimal currentBalance) {
    
}