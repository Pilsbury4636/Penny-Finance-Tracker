package com.penuel.finance.category;

import java.math.BigDecimal;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Positive;

/** Null takes the budget away. */
public record SetBudgetRequest(
    @Digits(integer = 15, fraction = 2, message = "must have at most 2 decimals and 15 digits before them") @Positive BigDecimal monthlyBudget
) {
}
