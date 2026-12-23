package com.penuel.finance.transactions;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

import com.penuel.finance.category.Category;

public record TransactionResponse(
    Long id,
    Long accountId,
    Long categoryId,
    TransactionType type,
    BigDecimal amount,
    LocalDate date,
    String description,
    Instant createdAt
) {
    public static TransactionResponse from(Transaction transaction) {
        Category category = transaction.getCategory();
        return new TransactionResponse(
            transaction.getId(),
            transaction.getAccount().getId(),
            category == null ? null : category.getId(),
            transaction.getTransactionType(),
            transaction.getAmount(),
            transaction.getDate(),
            transaction.getDescription(),
            transaction.getCreatedAt()
        );
    }
}