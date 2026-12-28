package com.penuel.finance.demo;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;

import com.penuel.finance.ServiceTest;
import com.penuel.finance.accounts.Account;
import com.penuel.finance.accounts.AccountService;
import com.penuel.finance.accounts.AccountType;
import com.penuel.finance.auth.TokenService;
import com.penuel.finance.category.CategoryService;
import com.penuel.finance.common.NotFoundException;
import com.penuel.finance.transactions.Transaction;
import com.penuel.finance.transactions.TransactionService;

class DemoServiceTest extends ServiceTest {

    @Autowired
    private DemoService demoService;
    @Autowired
    private TokenService tokenService;
    @Autowired
    private AccountService accountService;
    @Autowired
    private CategoryService categoryService;
    @Autowired
    private TransactionService transactionService;

    @Test
    void everyVisitorGetsTheirOwnSampleData() {
        Long first = demoService.start().user().getId();
        Long second = demoService.start().user().getId();

        assertThat(first).isNotEqualTo(second);
        assertThat(userService.getById(first).isDemo()).isTrue();
        assertThat(userService.getById(newUser()).isDemo()).isFalse();
        List<Account> accounts = accountService.getByUserId(first);
        assertThat(accounts).hasSize(4);
        assertThat(categoryService.listForUser(first)).hasSize(5)
                .filteredOn(category -> category.getMonthlyBudget() != null).hasSize(4);
        assertThat(accounts).filteredOn(account -> account.getType() == AccountType.CHECKING).singleElement()
                .satisfies(checking -> assertThat(
                        transactionService.listForAccount(checking.getId(), first, PageRequest.of(0, 100)))
                        .hasSizeGreaterThan(10)
                        .extracting(Transaction::getDate)
                        .allSatisfy(date -> assertThat(date).isBeforeOrEqualTo(LocalDate.now())));
        assertThatThrownBy(() -> accountService.get(accounts.getFirst().getId(), second))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void startingDeletesOnlyDemosWhoseLoginHasEnded() {
        Long realUserWithoutALogin = newUser();
        Long account = accountService.create(realUserWithoutALogin, "Checking", AccountType.CHECKING, null).getId();
        Long active = demoService.start().user().getId();
        Long ended = demoService.start().user().getId();
        tokenService.cancelAll(ended);

        demoService.start();

        assertThatThrownBy(() -> userService.getById(ended)).isInstanceOf(NotFoundException.class);
        assertThat(accountService.getByUserId(active)).hasSize(4);
        assertThat(accountService.get(account, realUserWithoutALogin)).isNotNull();
    }
}
