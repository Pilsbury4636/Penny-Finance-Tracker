package com.penuel.finance.accounts;

import java.math.BigDecimal;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.penuel.finance.common.ConflictException;
import com.penuel.finance.common.NotFoundException;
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
        if (accounts.existsByUserIdAndName(userId, trimmedName)) {
            throw new ConflictException("Account name already exists for this user");
        }
        return accounts.save(new Account(user, trimmedName, type, openingBalance));
    }

    @Transactional(readOnly = true)
    public List<Account> getByUserId(Long userId) {
        if (!users.existsById(userId)) {
            throw new NotFoundException("User not found");
        }
        return accounts.findByUserId(userId);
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

    @Transactional
    public void rename(Long accountId, Long userId, String newName) {
        Account account = get(accountId, userId);
        String trimmedName = newName != null ? newName.trim() : null;
        if (trimmedName == null || trimmedName.isEmpty()) {
            throw new IllegalArgumentException("Account name is required");
        }
        if (!account.getName().equals(trimmedName)
                && accounts.existsByUserIdAndName(userId, trimmedName)) {
            throw new ConflictException("Account name already exists for this user");
        }
        account.setName(trimmedName);
    }

    @Transactional
    public void delete(Long accountId, Long userId) {
        Account account = get(accountId, userId);
        if (transactions.existsByAccountId(accountId)) {
            throw new ConflictException("Account has transactions");
        }
        accounts.delete(account);
    }
}