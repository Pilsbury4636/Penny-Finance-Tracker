package com.penuel.finance.transactions;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

import com.penuel.finance.accounts.Account;
import com.penuel.finance.category.Category;

public record TransactionResponse(
    Long id,
    Long accountId,
    Long toAccountId,
    Long categoryId,
    TransactionType type,
    BigDecimal amount,
    LocalDate date,
    String description,
    Instant createdAt
) {
    public static TransactionResponse from(Transaction transaction) {
        Account toAccount = transaction.getToAccount();
        Category category = transaction.getCategory();
        return new TransactionResponse(
            transaction.getId(),
            transaction.getAccount().getId(),
            toAccount == null ? null : toAccount.getId(),
            category == null ? null : category.getId(),
            transaction.getTransactionType(),
            transaction.getAmount(),
            transaction.getDate(),
            transaction.getDescription(),
            transaction.getCreatedAt()
        );
    }
}