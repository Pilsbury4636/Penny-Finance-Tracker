package com.penuel.finance.transactions;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ImportTransactionsRequest(
    @NotEmpty @Size(max = 1000) List<@NotNull @Valid CreateTransactionRequest> transactions
) {
}
