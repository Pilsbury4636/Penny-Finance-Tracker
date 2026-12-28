package com.penuel.finance.transactions;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.penuel.finance.accounts.Account;
import com.penuel.finance.accounts.AccountService;
import com.penuel.finance.category.Category;
import com.penuel.finance.category.CategoryRepository;
import com.penuel.finance.common.ConflictException;
import com.penuel.finance.common.NotFoundException;

@Service
public class TransactionService {

    private static final LocalDate EARLIEST_DATE = LocalDate.of(1900, 1, 1);
    private static final int MAX_YEARS_AHEAD = 10;

    private final AccountService accountService;
    private final TransactionRepository transactions;
    private final CategoryRepository categories;

    public TransactionService(AccountService accountService, TransactionRepository transactions, CategoryRepository categories) {
        this.transactions = transactions;
        this.accountService = accountService;
        this.categories = categories;
    }

    @Transactional
    public Transaction create(Long userId, Long accountId, Long toAccountId, Long categoryId, TransactionType type, BigDecimal amount, LocalDate date, String description) {
        Account account = accountService.get(accountId, userId);
        validate(type, amount, date);
        Account toAccount = resolveToAccount(type, accountId, toAccountId, categoryId, userId);
        Category category = resolveCategory(categoryId, userId);
        return transactions.save(new Transaction(account, toAccount, category, type, amount, date, cleanDescription(description)));
    }

    /** Saves all of them, or none if one is refused. */
    @Transactional
    public void createAll(Long userId, List<CreateTransactionRequest> requests) {
        for (CreateTransactionRequest request : requests) {
            create(userId, request.accountId(), request.toAccountId(), request.categoryId(),
                    request.type(), request.amount(), request.date(), request.description());
        }
    }

    /** Finds the account a transfer goes to. Null for income and expenses, which stay in one account. */
    private Account resolveToAccount(TransactionType type, Long accountId, Long toAccountId, Long categoryId, Long userId) {
        if (type != TransactionType.TRANSFER) {
            if (toAccountId != null) {
                throw new IllegalArgumentException("Only a transfer can go to another account");
            }
            return null;
        }
        if (toAccountId == null) {
            throw new IllegalArgumentException("Choose the account the money goes to");
        }
        if (toAccountId.equals(accountId)) {
            throw new IllegalArgumentException("A transfer needs two different accounts");
        }
        if (categoryId != null) {
            throw new IllegalArgumentException("A transfer can't have a category");
        }
        return accountService.get(toAccountId, userId);
    }

    private Category resolveCategory(Long categoryId, Long userId) {
        if (categoryId == null) {
            return null;
        }
        return categories.findByIdAndUserId(categoryId, userId)
                .orElseThrow(() -> new NotFoundException("Category not found"));
    }

    private void validate(TransactionType type, BigDecimal amount, LocalDate date) {
        if (type == null) {
            throw new IllegalArgumentException("Type is required");
        }
        if (amount == null || amount.signum() <= 0) {
            throw new IllegalArgumentException("Amount must be greater than zero");
        }
        if (date == null) {
            throw new IllegalArgumentException("Date is required");
        }
        if (date.isBefore(EARLIEST_DATE) || date.isAfter(LocalDate.now().plusYears(MAX_YEARS_AHEAD))) {
            throw new IllegalArgumentException(
                    "Date must be after 1899 and at most " + MAX_YEARS_AHEAD + " years from now");
        }
    }

    private String cleanDescription(String description) {
        if (description == null || description.isBlank()) {
            return null;
        }
        return description.trim();
    }

    @Transactional(readOnly = true)
    public Transaction get(Long transactionId, Long userId) {
        return transactions.findByIdAndAccountUserId(transactionId, userId)
                .orElseThrow(() -> new NotFoundException("Transaction not found"));
    }

    @Transactional(readOnly = true)
    public Page<Transaction> listForAccount(Long accountId, Long userId, Pageable pageable) {
        accountService.get(accountId, userId);
        return transactions.findByAccountIdOrToAccountIdOrderByDateDesc(accountId, accountId, pageable);

    }

    @Transactional(readOnly = true)
    public List<Transaction> listForAccountBetween(Long accountId, Long userId, LocalDate from, LocalDate to) {
        if (from == null || to == null || from.isAfter(to)) {
            throw new IllegalArgumentException("Invalid date range");
        }
        accountService.get(accountId, userId);
        return transactions.findForAccountBetween(accountId, from, to);
    }

    @Transactional
    public Transaction update(Long transactionId, Long userId, Long toAccountId, Long categoryId, TransactionType type,
            BigDecimal amount, LocalDate date, String description) {
        Transaction transaction = get(transactionId, userId);
        validate(type, amount, date);

        Account toAccount = resolveToAccount(type, transaction.getAccount().getId(), toAccountId, categoryId, userId);
        Category category = resolveCategory(categoryId, userId);
        transaction.setToAccount(toAccount);
        transaction.setCategory(category);
        transaction.setTransactionType(type);
        transaction.setAmount(amount);
        transaction.setDate(date);
        transaction.setDescription(cleanDescription(description));
        return transaction;
    }

    /** What the user spent in one month, per category. */
    @Transactional(readOnly = true)
    public List<CategorySpending> spendingByCategory(Long userId, YearMonth month) {
        return transactions.sumExpensesByCategory(userId, month.atDay(1), month.atEndOfMonth());
    }

    @Transactional
    public void delete(Long transactionId, Long userId) {
        Transaction transaction = get(transactionId, userId);
        transactions.delete(transaction);
    }
}
