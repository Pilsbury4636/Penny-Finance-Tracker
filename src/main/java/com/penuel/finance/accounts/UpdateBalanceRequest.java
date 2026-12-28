package com.penuel.finance.accounts;

import java.math.BigDecimal;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;

public record UpdateBalanceRequest(
    @NotNull @Digits(integer = 15, fraction = 2, message = "must have at most 2 decimals and 15 digits before them") BigDecimal currentBalance
) {
}
