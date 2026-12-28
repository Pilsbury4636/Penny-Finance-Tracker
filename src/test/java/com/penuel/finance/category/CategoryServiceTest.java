package com.penuel.finance.category;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import com.penuel.finance.ServiceTest;
import com.penuel.finance.accounts.AccountService;
import com.penuel.finance.accounts.AccountType;
import com.penuel.finance.common.ConflictException;
import com.penuel.finance.common.NotFoundException;
import com.penuel.finance.transactions.TransactionService;
import com.penuel.finance.transactions.TransactionType;

class CategoryServiceTest extends ServiceTest {

    private static final Long UNKNOWN_ID = -1L;

    @Autowired
    private CategoryService categoryService;
    @Autowired
    private AccountService accountService;
    @Autowired
    private TransactionService transactionService;

    private Long owner;
    private Long stranger;

    @BeforeEach
    void createUsers() {
        owner = newUser();
        stranger = newUser();
    }

    @Test
    void createTrimsName() {
        assertThat(categoryService.create(owner, "  Food ", null).getName()).isEqualTo("Food");
    }

    @Test
    void createRejectsBlankNameAndUnknownUser() {
        assertThatThrownBy(() -> categoryService.create(owner, " ", null)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> categoryService.create(UNKNOWN_ID, "Food", null)).isInstanceOf(NotFoundException.class);
    }

    @Test
    void nameMustBeUniquePerUserIgnoringCase() {
        categoryService.create(owner, "Food", null);

        assertThatThrownBy(() -> categoryService.create(owner, "food", null)).isInstanceOf(ConflictException.class);
        assertThat(categoryService.create(stranger, "Food", null).getId()).isNotNull();
    }

    @Test
    void listIsAlphabeticalAndOnlyTheUsersOwn() {
        categoryService.create(owner, "Savings", null);
        categoryService.create(owner, "Food", null);
        categoryService.create(stranger, "Games", null);

        assertThat(categoryService.listForUser(owner)).extracting(Category::getName).containsExactly("Food", "Savings");
    }

    @Test
    void strangerCannotReachCategory() {
        Long id = categoryService.create(owner, "Food", null).getId();

        assertThatThrownBy(() -> categoryService.get(id, stranger)).isInstanceOf(NotFoundException.class);
        assertThatThrownBy(() -> categoryService.rename(id, stranger, "Stolen")).isInstanceOf(NotFoundException.class);
        assertThatThrownBy(() -> categoryService.setBudget(id, stranger, BigDecimal.TEN)).isInstanceOf(NotFoundException.class);
        assertThatThrownBy(() -> categoryService.delete(id, stranger)).isInstanceOf(NotFoundException.class);

        assertThat(categoryService.get(id, owner).getName()).isEqualTo("Food");
    }

    @Test
    void renameCanChangeOnlyTheCapitals() {
        Long id = categoryService.create(owner, "food", null).getId();

        categoryService.rename(id, owner, " Food ");

        assertThat(categoryService.get(id, owner).getName()).isEqualTo("Food");
    }

    @Test
    void renameRejectsNameOfAnotherCategory() {
        Long id = categoryService.create(owner, "Food", null).getId();
        categoryService.create(owner, "Savings", null);

        assertThatThrownBy(() -> categoryService.rename(id, owner, "SAVINGS")).isInstanceOf(ConflictException.class);
    }

    @Test
    void budgetCanBeSetChangedAndTakenAway() {
        Long id = categoryService.create(owner, "Food", new BigDecimal("300")).getId();
        assertThat(categoryService.get(id, owner).getMonthlyBudget()).isEqualByComparingTo("300");

        categoryService.setBudget(id, owner, new BigDecimal("250.50"));
        assertThat(categoryService.get(id, owner).getMonthlyBudget()).isEqualByComparingTo("250.50");

        categoryService.setBudget(id, owner, null);
        assertThat(categoryService.get(id, owner).getMonthlyBudget()).isNull();
    }

    @Test
    void deleteRemovesUnusedCategory() {
        Long id = categoryService.create(owner, "Food", null).getId();

        categoryService.delete(id, owner);

        assertThatThrownBy(() -> categoryService.get(id, owner)).isInstanceOf(NotFoundException.class);
    }

    @Test
    void deleteRefusesCategoryUsedByTransactions() {
        Long id = categoryService.create(owner, "Food", null).getId();
        Long accountId = accountService.create(owner, "Checking", AccountType.CHECKING, null).getId();
        transactionService.create(owner, accountId, null, id, TransactionType.EXPENSE, BigDecimal.TEN,
                LocalDate.of(2026, 12, 1), null);

        assertThatThrownBy(() -> categoryService.delete(id, owner)).isInstanceOf(ConflictException.class);
    }
}
