package com.penuel.finance.accounts;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import com.penuel.finance.common.CurrentUserId;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/accounts")
public class AccountController {
    
    private final AccountService accountService;

    public AccountController(AccountService accountService) {
        this.accountService = accountService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AccountResponse create(@CurrentUserId Long userId,
     @Valid @RequestBody CreateAccountRequest request) {
        Account account = accountService.create(
            userId, request.name(), request.type(),
            request.openingBalance());
        // A new account has no transactions yet, so it starts at its opening balance.
        return AccountResponse.from(account, account.getOpeningBalance());

    }

    @GetMapping("/{id}")
    public AccountResponse get(@CurrentUserId Long userId, @PathVariable Long id) {
        return AccountResponse.from(accountService.get(id, userId), accountService.currentBalance(id, userId));
    }

    @GetMapping
    public List<AccountResponse> list(@CurrentUserId Long userId) {
        List<Account> accounts = accountService.getByUserId(userId);
        Map<Long, BigDecimal> balances = accountService.currentBalances(userId, accounts);
        return accounts
            .stream()
            .map(account -> AccountResponse.from(account, balances.get(account.getId())))
            .toList();
    }

    @GetMapping("/{id}/balance")
    public BalanceResponse balance(@CurrentUserId Long userId, @PathVariable Long id) {
        BigDecimal openingBalance = accountService.get(id, userId).getOpeningBalance();
        BigDecimal currentBalance = accountService.currentBalance(id, userId);
        return new BalanceResponse(id, openingBalance, currentBalance);
    }

    @PutMapping("/{id}/balance")
    public BalanceResponse updateBalance(@CurrentUserId Long userId, @PathVariable Long id,
     @Valid @RequestBody UpdateBalanceRequest request) {
        accountService.updateBalance(id, userId, request.currentBalance());
        return balance(userId, id);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@CurrentUserId Long userId, @PathVariable Long id) {
        accountService.delete(id, userId);
    }

    @PatchMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void rename(@CurrentUserId Long userId, @PathVariable Long id,
     @Valid @RequestBody RenameAccountRequest request) {
        accountService.rename(id, userId, request.name());
    }
}