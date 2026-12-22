package com.penuel.finance.accounts;

import java.math.BigDecimal;

public record BalanceResponse(Long accountId, BigDecimal openingBalance, BigDecimal currentBalance) {
    
}