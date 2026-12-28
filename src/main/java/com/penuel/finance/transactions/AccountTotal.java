package com.penuel.finance.transactions;

import java.math.BigDecimal;

/** One account's income minus its expenses. */
public record AccountTotal(Long accountId, BigDecimal total) {
}
