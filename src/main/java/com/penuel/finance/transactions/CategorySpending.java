package com.penuel.finance.transactions;

import java.math.BigDecimal;

/** What was spent in one category. Id and name are null for expenses without a category. */
public record CategorySpending(Long categoryId, String categoryName, BigDecimal total) {
}
