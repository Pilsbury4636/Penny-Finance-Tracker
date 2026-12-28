package com.penuel.finance.demo;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.penuel.finance.accounts.Account;
import com.penuel.finance.accounts.AccountRepository;
import com.penuel.finance.accounts.AccountType;
import com.penuel.finance.auth.LoginResponse;
import com.penuel.finance.auth.TokenService;
import com.penuel.finance.category.Category;
import com.penuel.finance.category.CategoryRepository;
import com.penuel.finance.transactions.Transaction;
import com.penuel.finance.transactions.TransactionRepository;
import com.penuel.finance.transactions.TransactionType;
import com.penuel.finance.users.User;
import com.penuel.finance.users.UserRepository;
import com.penuel.finance.users.UserService;

/**
 * Gives every visitor who tries the demo a user of their own, filled with sample data. That way they never
 * see each other's changes, and nothing has to be reset.
 */
@Service
public class DemoService {

    private static final int MONTHS = 3;

    private final UserService userService;
    private final TokenService tokenService;
    private final UserRepository users;
    private final AccountRepository accounts;
    private final CategoryRepository categories;
    private final TransactionRepository transactions;

    public DemoService(UserService userService, TokenService tokenService, UserRepository users,
            AccountRepository accounts, CategoryRepository categories, TransactionRepository transactions) {
        this.userService = userService;
        this.tokenService = tokenService;
        this.users = users;
        this.accounts = accounts;
        this.categories = categories;
        this.transactions = transactions;
    }

    public record Demo(User user, LoginResponse login) {
    }

    /** Creates a demo user with sample data and logs them in. Also deletes the demos that have ended. */
    @Transactional
    public Demo start() {
        deleteEnded();
        User user = userService.createDemoUser();
        addSampleData(user, LocalDate.now());
        return new Demo(user, tokenService.createToken(user.getId()));
    }

    /** Nobody knows a demo user's password, so once their login has ended nobody can come back to the data. */
    private void deleteEnded() {
        List<Long> ended = users.findEndedDemos(Instant.now());
        if (ended.isEmpty()) {
            return;
        }
        transactions.deleteForUsers(ended);
        accounts.deleteForUsers(ended);
        categories.deleteForUsers(ended);
        users.deleteAllByIdInBatch(ended);
    }

    private void addSampleData(User user, LocalDate today) {
        Account checking = account(user, "Everyday checking", AccountType.CHECKING, "1240.50");
        Account savings = account(user, "Emergency savings", AccountType.SAVINGS, "5200");
        Account card = account(user, "Travel card", AccountType.CREDIT_CARD, "-185.20");
        account(user, "Wallet", AccountType.CASH, "60");

        Category rent = categories.save(new Category(user, "Rent", null));
        Category groceries = categories.save(new Category(user, "Groceries", new BigDecimal("300")));
        Category eatingOut = categories.save(new Category(user, "Eating out", new BigDecimal("60")));
        Category transport = categories.save(new Category(user, "Transport", new BigDecimal("50")));
        Category bills = categories.save(new Category(user, "Bills", new BigDecimal("150")));

        // The sample bank file in web/src/transactions/sampleFile.ts repeats the 71.36 and the 320 on the card.
        List<Transaction> sample = new ArrayList<>();
        for (int monthsAgo = MONTHS - 1; monthsAgo >= 0; monthsAgo--) {
            LocalDate first = today.withDayOfMonth(1).minusMonths(monthsAgo);
            // Makes the months differ a little.
            BigDecimal extra = new BigDecimal("4.35").multiply(BigDecimal.valueOf(monthsAgo));

            sample.add(income(checking, "1650", first, "Pay"));
            sample.add(expense(checking, rent, "1150", first, "Rent"));
            sample.add(transfer(checking, savings, "300", first.plusDays(1)));
            sample.add(expense(card, groceries, "68.42", first.plusDays(2), "Weekly shop", extra));
            sample.add(expense(checking, bills, "55", first.plusDays(4), "Internet"));
            sample.add(expense(card, eatingOut, "24.80", first.plusDays(6), "Pizza night", extra));
            sample.add(expense(card, groceries, "73.15", first.plusDays(9), "Weekly shop"));
            sample.add(expense(checking, transport, "45", first.plusDays(10), "Bus pass"));
            sample.add(income(checking, "1650", first.plusDays(14), "Pay"));
            sample.add(expense(card, groceries, "59.90", first.plusDays(16), "Weekly shop", extra));
            sample.add(expense(card, eatingOut, "41.25", first.plusDays(18), "Dinner with Sam"));
            sample.add(transfer(checking, card, "320", first.plusDays(19)));
            sample.add(expense(checking, bills, "82.17", first.plusDays(21), "Electricity", extra));
            sample.add(expense(card, groceries, "71.36", first.plusDays(23), "Weekly shop"));
            sample.add(expense(card, null, "18.99", first.plusDays(25), "Birthday card and gift"));
        }
        sample.removeIf(transaction -> transaction.getDate().isAfter(today));
        transactions.saveAll(sample);
    }

    private Account account(User user, String name, AccountType type, String openingBalance) {
        return accounts.save(new Account(user, name, type, new BigDecimal(openingBalance)));
    }

    private static Transaction income(Account account, String amount, LocalDate date, String description) {
        return new Transaction(account, null, null, TransactionType.INCOME, new BigDecimal(amount), date, description);
    }

    private static Transaction expense(Account account, Category category, String amount, LocalDate date,
            String description) {
        return expense(account, category, amount, date, description, BigDecimal.ZERO);
    }

    private static Transaction expense(Account account, Category category, String amount, LocalDate date,
            String description, BigDecimal extra) {
        return new Transaction(account, null, category, TransactionType.EXPENSE,
                new BigDecimal(amount).add(extra), date, description);
    }

    private static Transaction transfer(Account from, Account to, String amount, LocalDate date) {
        return new Transaction(from, to, null, TransactionType.TRANSFER, new BigDecimal(amount), date, null);
    }
}
