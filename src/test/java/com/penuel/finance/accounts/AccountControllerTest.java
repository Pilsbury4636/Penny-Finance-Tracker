package com.penuel.finance.accounts;

import static com.penuel.finance.TestLogin.asUser;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;

import com.penuel.finance.WebTestConfig;
import com.penuel.finance.users.User;

/** The user id and account id are different on purpose, so swapping them fails a test. */
@WebMvcTest(AccountController.class)
@Import(WebTestConfig.class)
class AccountControllerTest {

    private static final Long USER_ID = 7L;
    private static final Long ACCOUNT_ID = 42L;

    @Autowired
    private MockMvc mvc;
    @MockitoBean
    private AccountService accountService;

    private static Account checking() {
        Account account = new Account(new User("penny", "penny@example.com", "test-hash"), "Checking",
                AccountType.CHECKING, new BigDecimal("100"));
        ReflectionTestUtils.setField(account, "id", ACCOUNT_ID);
        return account;
    }

    @Test
    void createReturns201() throws Exception {
        when(accountService.create(USER_ID, "Checking", AccountType.CHECKING, new BigDecimal("100")))
                .thenReturn(checking());

        mvc.perform(post("/api/accounts").with(asUser(USER_ID)).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\": \"Checking\", \"type\": \"CHECKING\", \"openingBalance\": 100}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(42))
                .andExpect(jsonPath("$.name").value("Checking"))
                .andExpect(jsonPath("$.type").value("CHECKING"))
                .andExpect(jsonPath("$.openingBalance").value(100))
                .andExpect(jsonPath("$.currentBalance").value(100));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "{\"name\": \" \", \"type\": \"CASH\"}",
            "{\"name\": \"Wallet\"}",
            "{\"name\": \"Wallet\", \"type\": \"BANANA\"}"
    })
    void createRejectsInvalidBody(String body) throws Exception {
        mvc.perform(post("/api/accounts").with(asUser(USER_ID))
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(accountService);
    }

    @Test
    void listReturnsAccounts() throws Exception {
        List<Account> accounts = List.of(checking());
        when(accountService.getByUserId(USER_ID)).thenReturn(accounts);
        when(accountService.currentBalances(USER_ID, accounts)).thenReturn(Map.of(ACCOUNT_ID, new BigDecimal("250")));

        mvc.perform(get("/api/accounts").with(asUser(USER_ID)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(42))
                .andExpect(jsonPath("$[0].currentBalance").value(250));
    }

    @Test
    void getReturnsAccount() throws Exception {
        when(accountService.get(ACCOUNT_ID, USER_ID)).thenReturn(checking());
        when(accountService.currentBalance(ACCOUNT_ID, USER_ID)).thenReturn(new BigDecimal("250"));

        mvc.perform(get("/api/accounts/42").with(asUser(USER_ID)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(42))
                .andExpect(jsonPath("$.currentBalance").value(250));
    }

    @Test
    void balanceReturnsOpeningAndCurrent() throws Exception {
        when(accountService.get(ACCOUNT_ID, USER_ID)).thenReturn(checking());
        when(accountService.currentBalance(ACCOUNT_ID, USER_ID)).thenReturn(new BigDecimal("250"));

        mvc.perform(get("/api/accounts/42/balance").with(asUser(USER_ID)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accountId").value(42))
                .andExpect(jsonPath("$.openingBalance").value(100))
                .andExpect(jsonPath("$.currentBalance").value(250));
    }

    @Test
    void updateBalanceSavesAndReturnsTheBalance() throws Exception {
        when(accountService.get(ACCOUNT_ID, USER_ID)).thenReturn(checking());
        when(accountService.currentBalance(ACCOUNT_ID, USER_ID)).thenReturn(new BigDecimal("-12.34"));

        mvc.perform(put("/api/accounts/42/balance").with(asUser(USER_ID))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"currentBalance\": -12.34}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.currentBalance").value(-12.34));
        verify(accountService).updateBalance(ACCOUNT_ID, USER_ID, new BigDecimal("-12.34"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"{}", "{\"currentBalance\": 1.234}", "{\"currentBalance\": 1234567890123456}"})
    void updateBalanceRejectsInvalidBody(String body) throws Exception {
        mvc.perform(put("/api/accounts/42/balance").with(asUser(USER_ID))
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(accountService);
    }

    @Test
    void renameReturns204() throws Exception {
        mvc.perform(patch("/api/accounts/42").with(asUser(USER_ID))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"name\": \"Main\"}"))
                .andExpect(status().isNoContent());
        verify(accountService).rename(ACCOUNT_ID, USER_ID, "Main");
    }

    @Test
    void renameRejectsBlankName() throws Exception {
        mvc.perform(patch("/api/accounts/42").with(asUser(USER_ID))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"name\": \" \"}"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(accountService);
    }

    @Test
    void deleteReturns204() throws Exception {
        mvc.perform(delete("/api/accounts/42").with(asUser(USER_ID))).andExpect(status().isNoContent());
        verify(accountService).delete(ACCOUNT_ID, USER_ID);
    }
}
