package com.penuel.finance.transactions;

import java.math.BigDecimal;
import java.time.LocalDate;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record CreateTransactionRequest(
    @NotNull Long accountId, 
    Long toAccountId,
    Long categoryId,
    @NotNull TransactionType type,
    @NotNull LocalDate date,
    @Size(max = 255) String description,
    @NotNull @Digits(integer = 15, fraction = 2, message = "must have at most 2 decimals and 15 digits before them") @Positive BigDecimal amount) {
}