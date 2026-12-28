package com.penuel.finance.accounts;

import java.math.BigDecimal;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateAccountRequest(
    @NotBlank @Size(max = 100) String name,
    @NotNull AccountType type,
    @Digits(integer = 15, fraction = 2, message = "must have at most 2 decimals and 15 digits before them") BigDecimal openingBalance
) {   
}