package com.penuel.finance.accounts;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import com.penuel.finance.ServiceTest;
import com.penuel.finance.common.ConflictException;
import com.penuel.finance.common.NotFoundException;
import com.penuel.finance.transactions.TransactionService;
import com.penuel.finance.transactions.TransactionType;

class AccountServiceTest extends ServiceTest {

    private static final Long UNKNOWN_ID = -1L;
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 1);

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

    private Long newAccount(String name, String openingBalance) {
        return accountService.create(owner, name, AccountType.CHECKING, new BigDecimal(openingBalance)).getId();
    }

    private void addTransaction(Long accountId, TransactionType type, String amount) {
        transactionService.create(owner, accountId, null, null, type, new BigDecimal(amount), TODAY, null);
    }

    @Test
    void createTrimsNameAndDefaultsBalanceToZero() {
        Account account = accountService.create(owner, "  Wallet ", AccountType.CASH, null);

        assertThat(account.getName()).isEqualTo("Wallet");
        assertThat(account.getOpeningBalance()).isEqualByComparingTo("0");
    }

    @Test
    void createRejectsBlankNameAndUnknownUser() {
        assertThatThrownBy(() -> accountService.create(owner, " ", AccountType.CASH, null))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> accountService.create(UNKNOWN_ID, "Wallet", AccountType.CASH, null))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void nameMustBeUniquePerUserIgnoringCase() {
        newAccount("Checking", "0");

        assertThatThrownBy(() -> newAccount("CHECKING", "0")).isInstanceOf(ConflictException.class);
        assertThat(accountService.create(stranger, "Checking", AccountType.CHECKING, null).getId()).isNotNull();
    }

    @Test
    void listIsAlphabeticalAndOnlyTheUsersOwn() {
        Long savings = newAccount("Savings", "0");
        Long cash = newAccount("Cash", "0");
        accountService.create(stranger, "Theirs", AccountType.CHECKING, null);

        assertThat(accountService.getByUserId(owner)).extracting(Account::getId).containsExactly(cash, savings);
    }

    @Test
    void strangerCannotReachAccount() {
        Long id = newAccount("Checking", "100");

        assertThatThrownBy(() -> accountService.get(id, stranger)).isInstanceOf(NotFoundException.class);
        assertThatThrownBy(() -> accountService.currentBalance(id, stranger)).isInstanceOf(NotFoundException.class);
        assertThatThrownBy(() -> accountService.updateBalance(id, stranger, BigDecimal.ONE))
                .isInstanceOf(NotFoundException.class);
        assertThatThrownBy(() -> accountService.rename(id, stranger, "Stolen")).isInstanceOf(NotFoundException.class);
        assertThatThrownBy(() -> accountService.delete(id, stranger)).isInstanceOf(NotFoundException.class);

        assertThat(accountService.get(id, owner).getName()).isEqualTo("Checking");
        assertThat(accountService.currentBalance(id, owner)).isEqualByComparingTo("100");
    }

    @Test
    void currentBalanceAddsIncomeAndSubtractsExpenses() {
        Long id = newAccount("Checking", "1250.00");
        Long other = newAccount("Savings", "10");
        assertThat(accountService.currentBalance(id, owner)).isEqualByComparingTo("1250");

        addTransaction(id, TransactionType.INCOME, "500");
        addTransaction(id, TransactionType.EXPENSE, "75.25");
        addTransaction(other, TransactionType.INCOME, "9999");

        assertThat(accountService.currentBalance(id, owner)).isEqualByComparingTo("1674.75");
    }

    @Test
    void currentBalancesCoversEveryAccountOfTheUserOnly() {
        Long checking = newAccount("Checking", "100");
        Long savings = newAccount("Savings", "10");
        Long theirs = accountService.create(stranger, "Theirs", AccountType.CASH, null).getId();
        addTransaction(checking, TransactionType.INCOME, "50");
        addTransaction(checking, TransactionType.EXPENSE, "20.25");

        Map<Long, BigDecimal> balances = accountService.currentBalances(owner, accountService.getByUserId(owner));
        assertThat(balances).containsOnlyKeys(checking, savings).doesNotContainKey(theirs);
        assertThat(balances.get(checking)).isEqualByComparingTo("129.75");
        assertThat(balances.get(savings)).isEqualByComparingTo("10");
    }

    @Test
    void updateBalanceMovesTheOpeningBalanceAndKeepsTransactions() {
        Long id = newAccount("Checking", "100");
        addTransaction(id, TransactionType.INCOME, "50");
        addTransaction(id, TransactionType.EXPENSE, "20.25");

        accountService.updateBalance(id, owner, new BigDecimal("-10.50"));

        assertThat(accountService.currentBalance(id, owner)).isEqualByComparingTo("-10.50");
        assertThat(accountService.get(id, owner).getOpeningBalance()).isEqualByComparingTo("-40.25");

        addTransaction(id, TransactionType.INCOME, "1");
        assertThat(accountService.currentBalance(id, owner)).isEqualByComparingTo("-9.50");
    }

    @Test
    void renameSavesTrimmedName() {
        Long id = newAccount("Checking", "0");

        accountService.rename(id, owner, " Main ");

        assertThat(accountService.get(id, owner).getName()).isEqualTo("Main");
    }

    @Test
    void renameRejectsTakenNameButCanChangeOnlyTheCapitals() {
        Long id = newAccount("Checking", "0");
        newAccount("Savings", "0");

        assertThatThrownBy(() -> accountService.rename(id, owner, "savings")).isInstanceOf(ConflictException.class);
        accountService.rename(id, owner, "CHECKING");
        assertThat(accountService.get(id, owner).getName()).isEqualTo("CHECKING");
    }

    @Test
    void deleteRemovesEmptyAccount() {
        Long id = newAccount("Checking", "0");

        accountService.delete(id, owner);

        assertThatThrownBy(() -> accountService.get(id, owner)).isInstanceOf(NotFoundException.class);
    }

    @Test
    void transferMovesMoneyBetweenBothBalances() {
        Long checking = newAccount("Checking", "100");
        Long card = newAccount("Card", "-50");
        transactionService.create(owner, checking, card, null, TransactionType.TRANSFER, new BigDecimal("30.25"), TODAY, null);

        assertThat(accountService.currentBalance(checking, owner)).isEqualByComparingTo("69.75");
        assertThat(accountService.currentBalance(card, owner)).isEqualByComparingTo("-19.75");
        Map<Long, BigDecimal> balances = accountService.currentBalances(owner, accountService.getByUserId(owner));
        assertThat(balances.get(checking)).isEqualByComparingTo("69.75");
        assertThat(balances.get(card)).isEqualByComparingTo("-19.75");
        assertThatThrownBy(() -> accountService.delete(card, owner)).isInstanceOf(ConflictException.class);
    }

    @Test
    void deleteRefusesAccountWithTransactions() {
        Long id = newAccount("Checking", "0");
        addTransaction(id, TransactionType.INCOME, "1");

        assertThatThrownBy(() -> accountService.delete(id, owner))
                .isInstanceOf(ConflictException.class)
                .hasMessage("Account has transactions");
    }
}
