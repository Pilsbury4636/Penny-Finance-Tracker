package com.penuel.finance.accounts;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.penuel.finance.common.ConflictException;
import com.penuel.finance.common.NotFoundException;
import com.penuel.finance.transactions.AccountTotal;
import com.penuel.finance.transactions.TransactionRepository;
import com.penuel.finance.users.User;
import com.penuel.finance.users.UserRepository;

@Service
public class AccountService {

    private final AccountRepository accounts;
    private final UserRepository users;
    private final TransactionRepository transactions;

    public AccountService(AccountRepository accounts, UserRepository users, TransactionRepository transactions) {
        this.accounts = accounts;
        this.users = users;
        this.transactions = transactions;
    }

    @Transactional
    public Account create(Long userId, String name, AccountType type, BigDecimal openingBalance) {
        User user = users.findById(userId)
                .orElseThrow(() -> new NotFoundException("User not found"));

        String trimmedName = name != null ? name.trim() : null;
        if (trimmedName == null || trimmedName.isEmpty()) {
            throw new IllegalArgumentException("Account name is required");
        }
        if (accounts.existsByUserIdAndNameIgnoreCase(userId, trimmedName)) {
            throw new ConflictException("Account name already exists for this user");
        }
        return accounts.save(new Account(user, trimmedName, type, openingBalance));
    }

    @Transactional(readOnly = true)
    public List<Account> getByUserId(Long userId) {
        if (!users.existsById(userId)) {
            throw new NotFoundException("User not found");
        }
        return accounts.findByUserIdOrderByNameAsc(userId);
    }

    @Transactional(readOnly = true)
    public Account get(Long accountId, Long userId) {
        return accounts.findByIdAndUserId(accountId, userId)
                .orElseThrow(() -> new NotFoundException("Account not found"));
    }

    @Transactional(readOnly = true)
    public BigDecimal currentBalance(Long accountId, Long userId) {
        Account account = get(accountId, userId);
        return account.getOpeningBalance().add(transactions.sumForAccount(accountId));
    }

    /** The current balance of each of these accounts, by account id. They must all be this user's. */
    @Transactional(readOnly = true)
    public Map<Long, BigDecimal> currentBalances(Long userId, List<Account> usersAccounts) {
        Map<Long, BigDecimal> totals = transactions.sumPerAccount(userId).stream()
                .collect(Collectors.toMap(AccountTotal::accountId, AccountTotal::total));
        return usersAccounts.stream()
                .collect(Collectors.toMap(Account::getId, account ->
                        account.getOpeningBalance().add(totals.getOrDefault(account.getId(), BigDecimal.ZERO))));
    }

    /** Moves the opening balance so that, with the transactions added, the account ends up at newBalance. */
    @Transactional
    public void updateBalance(Long accountId, Long userId, BigDecimal newBalance) {
        Account account = get(accountId, userId);
        account.setOpeningBalance(newBalance.subtract(transactions.sumForAccount(accountId)));
    }

    @Transactional
    public void rename(Long accountId, Long userId, String newName) {
        Account account = get(accountId, userId);
        String trimmedName = newName != null ? newName.trim() : null;
        if (trimmedName == null || trimmedName.isEmpty()) {
            throw new IllegalArgumentException("Account name is required");
        }
        if (accounts.existsByUserIdAndNameIgnoreCaseAndIdNot(userId, trimmedName, accountId)) {
            throw new ConflictException("Account name already exists for this user");
        }
        account.setName(trimmedName);
    }

    @Transactional
    public void delete(Long accountId, Long userId) {
        Account account = get(accountId, userId);
        if (transactions.existsByAccountIdOrToAccountId(accountId, accountId)) {
            throw new ConflictException("Account has transactions");
        }
        accounts.delete(account);
    }
}