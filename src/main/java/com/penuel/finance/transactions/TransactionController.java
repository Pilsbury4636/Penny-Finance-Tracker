package com.penuel.finance.transactions;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PagedModel;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.penuel.finance.common.CurrentUserId;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/transactions")
public class TransactionController {
    private final TransactionService transactionService;

    public TransactionController(TransactionService transactionService) {
        this.transactionService = transactionService;
    }
    
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TransactionResponse create(@CurrentUserId Long userId, @Valid @RequestBody CreateTransactionRequest request) {
        Transaction transaction = transactionService.create(
        userId, request.accountId(), request.toAccountId(), request.categoryId(),
        request.type(), request.amount(), request.date(), request.description());

        return TransactionResponse.from(transaction);
    }

    @PostMapping("/import")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void createAll(@CurrentUserId Long userId, @Valid @RequestBody ImportTransactionsRequest request) {
        transactionService.createAll(userId, request.transactions());
    }

    @GetMapping("/{id}")
    public TransactionResponse get(@CurrentUserId Long userId, @PathVariable Long id) {
        return TransactionResponse.from(transactionService.get(id, userId));
    }

    @PutMapping("/{id}")
    public TransactionResponse update(@CurrentUserId Long userId, @PathVariable Long id,
            @Valid @RequestBody UpdateTransactionRequest request) {
        Transaction transaction = transactionService.update(
                id, userId, request.toAccountId(), request.categoryId(),
                request.type(), request.amount(), request.date(), request.description());

        return TransactionResponse.from(transaction);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@CurrentUserId Long userId, @PathVariable Long id) {
        transactionService.delete(id, userId);
    }

    @GetMapping
    public PagedModel<TransactionResponse> list(@CurrentUserId Long userId,
        @RequestParam Long accountId, Pageable pageable) {
            return new PagedModel<>(
                    transactionService.listForAccount(accountId, userId, pageable)
                    .map(TransactionResponse::from)
            );
        }
    
    @GetMapping("/spending")
    public List<CategorySpending> spending(@CurrentUserId Long userId, @RequestParam YearMonth month) {
        return transactionService.spendingByCategory(userId, month);
    }

    @GetMapping("/range")
    public List<TransactionResponse> listBetween(@CurrentUserId Long userId, 
        @RequestParam Long accountId,
        @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
        @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to
        ) {
            return transactionService.listForAccountBetween(accountId, userId, from, to)
                .stream()
                .map(TransactionResponse::from)
                .toList();
        }
}