package com.penuel.finance.category;

import java.math.BigDecimal;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record CreateCategoryRequest(
    @NotBlank @Size(max=50) String name,
    @Digits(integer = 15, fraction = 2, message = "must have at most 2 decimals and 15 digits before them") @Positive BigDecimal monthlyBudget
) {
}