package com.penuel.finance.accounts;

import java.math.BigDecimal;
import java.util.List;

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
        return AccountResponse.from(account);

    }

    @GetMapping("/{id}")
    public AccountResponse get(@CurrentUserId Long userId, @PathVariable Long id) {
        return AccountResponse.from(accountService.get(id, userId));
    }

    @GetMapping
    public List<AccountResponse> list(@CurrentUserId Long userId) {
        return accountService.getByUserId(userId)
            .stream()
            .map(AccountResponse::from)
            .toList();
    }

    @GetMapping("/{id}/balance")
    public BalanceResponse balance(@CurrentUserId Long userId, @PathVariable Long id) {
        BigDecimal openingBalance = accountService.get(id, userId).getOpeningBalance();
        BigDecimal currentBalance = accountService.currentBalance(id, userId);
        return new BalanceResponse(id, openingBalance, currentBalance);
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