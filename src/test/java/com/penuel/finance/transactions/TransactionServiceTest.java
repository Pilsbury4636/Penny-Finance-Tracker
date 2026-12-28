package com.penuel.finance.transactions;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

import com.penuel.finance.ServiceTest;
import com.penuel.finance.accounts.AccountService;
import com.penuel.finance.accounts.AccountType;
import com.penuel.finance.category.CategoryService;
import com.penuel.finance.common.NotFoundException;

class TransactionServiceTest extends ServiceTest {

    private static final LocalDate DEC_1 = LocalDate.of(2026, 12, 1);
    private static final LocalDate DEC_15 = LocalDate.of(2026, 12, 15);
    private static final LocalDate DEC_31 = LocalDate.of(2026, 12, 31);

    @Autowired
    private TransactionService transactionService;
    @Autowired
    private AccountService accountService;
    @Autowired
    private CategoryService categoryService;

    private Long owner;
    private Long stranger;
    private Long accountId;
    private Long categoryId;

    @BeforeEach
    void createUsersAccountAndCategory() {
        owner = newUser();
        stranger = newUser();
        accountId = accountService.create(owner, "Checking", AccountType.CHECKING, null).getId();
        categoryId = categoryService.create(owner, "Food", null).getId();
    }

    private Transaction expense(LocalDate date) {
        return transactionService.create(owner, accountId, null, categoryId, TransactionType.EXPENSE,
                BigDecimal.TEN, date, "lunch");
    }

    @Test
    void createSavesEveryField() {
        Long id = transactionService.create(owner, accountId, null, categoryId, TransactionType.EXPENSE,
                new BigDecimal("50.25"), DEC_1, "  groceries ").getId();

        // Also proves the response can be built after the database session has closed.
        TransactionResponse saved = TransactionResponse.from(transactionService.get(id, owner));

        assertThat(saved.accountId()).isEqualTo(accountId);
        assertThat(saved.categoryId()).isEqualTo(categoryId);
        assertThat(saved.type()).isEqualTo(TransactionType.EXPENSE);
        assertThat(saved.amount()).isEqualByComparingTo("50.25");
        assertThat(saved.date()).isEqualTo(DEC_1);
        assertThat(saved.description()).isEqualTo("groceries");
    }

    @Test
    void createAllSavesEveryOneOrNone() {
        Long strangersAccount = accountService.create(stranger, "Theirs", AccountType.CASH, null).getId();
        var lunch = new CreateTransactionRequest(accountId, null, categoryId, TransactionType.EXPENSE, DEC_1, "lunch", BigDecimal.TEN);
        var pay = new CreateTransactionRequest(accountId, null, null, TransactionType.INCOME, DEC_15, "pay", BigDecimal.ONE);
        var notTheirs = new CreateTransactionRequest(strangersAccount, null, null, TransactionType.INCOME, DEC_15, "pay", BigDecimal.ONE);

        assertThatThrownBy(() -> transactionService.createAll(owner, List.of(lunch, notTheirs)))
                .isInstanceOf(NotFoundException.class);
        assertThat(transactionService.listForAccountBetween(accountId, owner, DEC_1, DEC_31)).isEmpty();

        transactionService.createAll(owner, List.of(lunch, pay));
        assertThat(transactionService.listForAccountBetween(accountId, owner, DEC_1, DEC_31))
                .extracting(Transaction::getDescription).containsExactly("pay", "lunch");
    }

    @Test
    void categoryAndDescriptionAreOptional() {
        Transaction transaction = transactionService.create(owner, accountId, null, null, TransactionType.INCOME,
                BigDecimal.ONE, DEC_1, "  ");

        assertThat(transaction.getCategory()).isNull();
        assertThat(transaction.getDescription()).isNull();
    }

    @Test
    void spendingAddsUpOneMonthPerCategory() {
        Long secondAccount = accountService.create(owner, "Cash", AccountType.CASH, null).getId();
        Long rent = categoryService.create(owner, "Rent", null).getId();
        expense(DEC_1);
        expense(DEC_31);
        spend(secondAccount, rent, "50.25", DEC_15);
        spend(secondAccount, categoryId, "5.50", DEC_15);
        spend(accountId, null, "3", DEC_15);

        // None of these count: the months around it, income, and another user.
        expense(DEC_1.minusDays(1));
        expense(DEC_31.plusDays(1));
        transactionService.create(owner, accountId, null, categoryId, TransactionType.INCOME, BigDecimal.TEN, DEC_15, null);
        Long strangersAccount = accountService.create(stranger, "Checking", AccountType.CHECKING, null).getId();
        transactionService.create(stranger, strangersAccount, null, null, TransactionType.EXPENSE, BigDecimal.TEN, DEC_15, null);

        assertThat(transactionService.spendingByCategory(owner, YearMonth.of(2026, 12)))
                .usingRecursiveComparison().withComparatorForType(BigDecimal::compareTo, BigDecimal.class)
                .isEqualTo(List.of(
                        new CategorySpending(rent, "Rent", new BigDecimal("50.25")),
                        new CategorySpending(categoryId, "Food", new BigDecimal("25.50")),
                        new CategorySpending(null, null, new BigDecimal("3"))));
        assertThat(transactionService.spendingByCategory(owner, YearMonth.of(2020, 1))).isEmpty();
    }

    private void spend(Long account, Long category, String amount, LocalDate date) {
        transactionService.create(owner, account, null, category, TransactionType.EXPENSE, new BigDecimal(amount), date, null);
    }

    @Test
    void transferIsListedInBothAccountsAndIsNotSpending() {
        Long card = accountService.create(owner, "Card", AccountType.CREDIT_CARD, null).getId();
        Long id = transfer(card, null).getId();
        Long other = expense(DEC_15).getId();

        assertThat(TransactionResponse.from(transactionService.get(id, owner)).toAccountId()).isEqualTo(card);
        // Sorted the way the website asks for it.
        PageRequest latestFirst = PageRequest.of(0, 20, Sort.by("id").descending());
        assertThat(transactionService.listForAccount(accountId, owner, latestFirst))
                .extracting(Transaction::getId).containsExactly(other, id);
        assertThat(transactionService.listForAccount(card, owner, latestFirst))
                .extracting(Transaction::getId).containsExactly(id);
        assertThat(transactionService.listForAccountBetween(card, owner, DEC_1, DEC_31))
                .extracting(Transaction::getId).containsExactly(id);
        assertThat(transactionService.spendingByCategory(owner, YearMonth.of(2026, 12)))
                .extracting(CategorySpending::total).singleElement().satisfies(
                        total -> assertThat(total).isEqualByComparingTo("10"));
    }

    @Test
    void transferNeedsAnotherAccountOfTheSameUserAndNoCategory() {
        Long card = accountService.create(owner, "Card", AccountType.CREDIT_CARD, null).getId();
        Long theirs = accountService.create(stranger, "Theirs", AccountType.CASH, null).getId();

        assertThatThrownBy(() -> transfer(null, null)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> transfer(accountId, null)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> transfer(card, categoryId)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> transfer(theirs, null)).isInstanceOf(NotFoundException.class);
        assertThatThrownBy(() -> transactionService.create(owner, accountId, card, null, TransactionType.EXPENSE,
                BigDecimal.TEN, DEC_1, null)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void expenseCanBecomeATransferAndBack() {
        Long card = accountService.create(owner, "Card", AccountType.CREDIT_CARD, null).getId();
        Long id = expense(DEC_1).getId();

        transactionService.update(id, owner, card, null, TransactionType.TRANSFER, BigDecimal.TEN, DEC_1, null);
        assertThat(accountService.currentBalance(card, owner)).isEqualByComparingTo("10");

        transactionService.update(id, owner, null, categoryId, TransactionType.EXPENSE, BigDecimal.TEN, DEC_1, null);
        assertThat(accountService.currentBalance(card, owner)).isEqualByComparingTo("0");
        assertThat(accountService.currentBalance(accountId, owner)).isEqualByComparingTo("-10");
    }

    private Transaction transfer(Long toAccountId, Long category) {
        return transactionService.create(owner, accountId, toAccountId, category, TransactionType.TRANSFER,
                BigDecimal.TEN, DEC_1, null);
    }

    @Test
    void createRejectsInvalidValues() {
        assertInvalid(null, BigDecimal.ONE, DEC_1);
        assertInvalid(TransactionType.INCOME, null, DEC_1);
        assertInvalid(TransactionType.INCOME, BigDecimal.ZERO, DEC_1);
        assertInvalid(TransactionType.INCOME, new BigDecimal("-5"), DEC_1);
        assertInvalid(TransactionType.INCOME, BigDecimal.ONE, null);
    }

    @Test
    void createAndUpdateRejectImpossibleDates() {
        LocalDate lastAllowed = LocalDate.now().plusYears(10);
        assertInvalid(TransactionType.INCOME, BigDecimal.ONE, LocalDate.of(26, 12, 26));
        assertInvalid(TransactionType.INCOME, BigDecimal.ONE, LocalDate.of(1899, 12, 31));
        // Two days, so the test still holds if midnight passes while it runs.
        assertInvalid(TransactionType.INCOME, BigDecimal.ONE, lastAllowed.plusDays(2));

        Long id = expense(LocalDate.of(1900, 1, 1)).getId();
        assertThat(expense(lastAllowed).getId()).isNotNull();
        assertThatThrownBy(() -> transactionService.update(id, owner, null, null, TransactionType.INCOME,
                BigDecimal.ONE, LocalDate.of(20266, 12, 26), null)).isInstanceOf(IllegalArgumentException.class);
    }

    private void assertInvalid(TransactionType type, BigDecimal amount, LocalDate date) {
        assertThatThrownBy(() -> transactionService.create(owner, accountId, null, null, type, amount, date, null))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void cannotUseAnotherUsersAccountOrCategory() {
        Long strangersCategory = categoryService.create(stranger, "Food", null).getId();
        Long id = expense(DEC_1).getId();

        assertThatThrownBy(() -> transactionService.create(stranger, accountId, null, null, TransactionType.INCOME,
                BigDecimal.ONE, DEC_1, null))
                .isInstanceOf(NotFoundException.class).hasMessage("Account not found");
        assertThatThrownBy(() -> transactionService.create(owner, accountId, null, strangersCategory,
                TransactionType.INCOME, BigDecimal.ONE, DEC_1, null))
                .isInstanceOf(NotFoundException.class).hasMessage("Category not found");
        assertThatThrownBy(() -> transactionService.update(id, owner, null, strangersCategory,
                TransactionType.INCOME, BigDecimal.ONE, DEC_1, null))
                .isInstanceOf(NotFoundException.class).hasMessage("Category not found");
    }

    @Test
    void strangerCannotReachTransactions() {
        Long id = expense(DEC_1).getId();

        assertThatThrownBy(() -> transactionService.get(id, stranger)).isInstanceOf(NotFoundException.class);
        assertThatThrownBy(() -> transactionService.update(id, stranger, null, null, TransactionType.INCOME,
                BigDecimal.ONE, DEC_1, null)).isInstanceOf(NotFoundException.class);
        assertThatThrownBy(() -> transactionService.delete(id, stranger)).isInstanceOf(NotFoundException.class);
        assertThatThrownBy(() -> transactionService.listForAccount(accountId, stranger, PageRequest.of(0, 20)))
                .isInstanceOf(NotFoundException.class);
        assertThatThrownBy(() -> transactionService.listForAccountBetween(accountId, stranger, DEC_1, DEC_31))
                .isInstanceOf(NotFoundException.class);

        assertThat(transactionService.get(id, owner).getAmount()).isEqualByComparingTo("10");
    }

    @Test
    void updateReplacesEveryFieldAndCanRemoveCategory() {
        Long id = expense(DEC_1).getId();

        transactionService.update(id, owner, null, null, TransactionType.INCOME, new BigDecimal("99.5"), DEC_15, "refund");

        Transaction saved = transactionService.get(id, owner);
        assertThat(saved.getCategory()).isNull();
        assertThat(saved.getTransactionType()).isEqualTo(TransactionType.INCOME);
        assertThat(saved.getAmount()).isEqualByComparingTo("99.5");
        assertThat(saved.getDate()).isEqualTo(DEC_15);
        assertThat(saved.getDescription()).isEqualTo("refund");
    }

    @Test
    void deleteRemovesTransaction() {
        Long id = expense(DEC_1).getId();

        transactionService.delete(id, owner);

        assertThatThrownBy(() -> transactionService.get(id, owner)).isInstanceOf(NotFoundException.class);
    }

    @Test
    void listIsPagedNewestFirst() {
        expense(DEC_15);
        expense(DEC_1);
        expense(DEC_31);

        Page<Transaction> first = transactionService.listForAccount(accountId, owner, PageRequest.of(0, 2));
        Page<Transaction> second = transactionService.listForAccount(accountId, owner, PageRequest.of(1, 2));

        assertThat(first).extracting(Transaction::getDate).containsExactly(DEC_31, DEC_15);
        assertThat(second).extracting(Transaction::getDate).containsExactly(DEC_1);
        assertThat(first.getTotalElements()).isEqualTo(3);
    }

    @Test
    void dateRangeIncludesBothEnds() {
        expense(DEC_1.minusDays(1));
        expense(DEC_1);
        expense(DEC_15);
        expense(DEC_31);

        assertThat(transactionService.listForAccountBetween(accountId, owner, DEC_1, DEC_15))
                .extracting(Transaction::getDate).containsExactly(DEC_15, DEC_1);
    }

    @Test
    void dateRangeRejectsMissingOrReversedDates() {
        assertThatThrownBy(() -> transactionService.listForAccountBetween(accountId, owner, DEC_31, DEC_1))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> transactionService.listForAccountBetween(accountId, owner, null, DEC_1))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
