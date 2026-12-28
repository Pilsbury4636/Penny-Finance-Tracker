package com.penuel.finance.transactions;

import static com.penuel.finance.TestLogin.asUser;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Collections;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;

import com.penuel.finance.WebTestConfig;
import com.penuel.finance.accounts.Account;
import com.penuel.finance.accounts.AccountType;
import com.penuel.finance.category.Category;
import com.penuel.finance.users.User;

/** Every id is different on purpose, so swapping any two of them fails a test. */
@WebMvcTest(TransactionController.class)
@Import(WebTestConfig.class)
class TransactionControllerTest {

    private static final Long USER_ID = 7L;
    private static final Long ACCOUNT_ID = 42L;
    private static final Long TO_ACCOUNT_ID = 43L;
    private static final Long CATEGORY_ID = 5L;
    private static final Long TRANSACTION_ID = 99L;
    private static final BigDecimal AMOUNT = new BigDecimal("50.25");
    private static final LocalDate DATE = LocalDate.of(2026, 12, 1);

    private static final String IMPORTED = """
            {"accountId": 42, "categoryId": 5, "type": "EXPENSE", "amount": 50.25,
             "date": "2026-12-01", "description": "lunch"}""";

    @Autowired
    private MockMvc mvc;
    @MockitoBean
    private TransactionService transactionService;

    private static Transaction lunch() {
        User user = new User("penny", "penny@example.com", "test-hash");
        Account account = new Account(user, "Checking", AccountType.CHECKING, null);
        Account toAccount = new Account(user, "Card", AccountType.CREDIT_CARD, null);
        Category category = new Category(user, "Food", null);
        Transaction transaction = new Transaction(account, toAccount, category, TransactionType.EXPENSE, AMOUNT, DATE, "lunch");
        ReflectionTestUtils.setField(account, "id", ACCOUNT_ID);
        ReflectionTestUtils.setField(toAccount, "id", TO_ACCOUNT_ID);
        ReflectionTestUtils.setField(category, "id", CATEGORY_ID);
        ReflectionTestUtils.setField(transaction, "id", TRANSACTION_ID);
        return transaction;
    }

    @Test
    void createPassesEveryFieldAndReturns201() throws Exception {
        when(transactionService.create(USER_ID, ACCOUNT_ID, TO_ACCOUNT_ID, CATEGORY_ID, TransactionType.EXPENSE, AMOUNT, DATE, "lunch"))
                .thenReturn(lunch());

        mvc.perform(post("/api/transactions").with(asUser(USER_ID)).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"accountId": 42, "toAccountId": 43, "categoryId": 5, "type": "EXPENSE",
                                 "amount": 50.25, "date": "2026-12-01", "description": "lunch"}"""))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(99))
                .andExpect(jsonPath("$.accountId").value(42))
                .andExpect(jsonPath("$.toAccountId").value(43))
                .andExpect(jsonPath("$.categoryId").value(5))
                .andExpect(jsonPath("$.type").value("EXPENSE"))
                .andExpect(jsonPath("$.amount").value(50.25))
                .andExpect(jsonPath("$.date").value("2026-12-01"))
                .andExpect(jsonPath("$.description").value("lunch"));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "{\"type\": \"EXPENSE\", \"amount\": 1, \"date\": \"2026-12-01\"}",
            "{\"accountId\": 42, \"type\": \"EXPENSE\", \"amount\": 0, \"date\": \"2026-12-01\"}",
            "{\"accountId\": 42, \"type\": \"EXPENSE\", \"amount\": 1.234, \"date\": \"2026-12-01\"}",
            "{\"accountId\": 42, \"type\": \"EXPENSE\", \"amount\": 1}",
            "{\"accountId\": 42, \"type\": \"EXPENSE\", \"amount\": 1, \"date\": \"nope\"}"
    })
    void createRejectsInvalidBody(String body) throws Exception {
        mvc.perform(post("/api/transactions").with(asUser(USER_ID))
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(transactionService);
    }

    @Test
    void importPassesEveryTransactionAndReturns204() throws Exception {
        mvc.perform(post("/api/transactions/import").with(asUser(USER_ID)).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"transactions\": [" + IMPORTED + "]}"))
                .andExpect(status().isNoContent());
        verify(transactionService).createAll(USER_ID, List.of(new CreateTransactionRequest(
                ACCOUNT_ID, null, CATEGORY_ID, TransactionType.EXPENSE, DATE, "lunch", AMOUNT)));
    }

    @Test
    void importRejectsNoneTooManyOrOneInvalid() throws Exception {
        String tooMany = String.join(",", Collections.nCopies(1001, IMPORTED));
        for (String list : List.of("", "null", tooMany, IMPORTED + "," + IMPORTED.replace("50.25", "-1"))) {
            mvc.perform(post("/api/transactions/import").with(asUser(USER_ID)).contentType(MediaType.APPLICATION_JSON)
                            .content("{\"transactions\": [" + list + "]}"))
                    .andExpect(status().isBadRequest());
        }
        verifyNoInteractions(transactionService);
    }

    @Test
    void spendingPassesTheMonthAndReturnsTotals() throws Exception {
        when(transactionService.spendingByCategory(USER_ID, YearMonth.of(2026, 12)))
                .thenReturn(List.of(new CategorySpending(CATEGORY_ID, "Food", AMOUNT)));

        mvc.perform(get("/api/transactions/spending?month=2026-12").with(asUser(USER_ID)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].categoryId").value(5))
                .andExpect(jsonPath("$[0].categoryName").value("Food"))
                .andExpect(jsonPath("$[0].total").value(50.25));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "?month=2026-13", "?month=december"})
    void spendingRejectsAMissingOrInvalidMonth(String query) throws Exception {
        mvc.perform(get("/api/transactions/spending" + query).with(asUser(USER_ID)))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(transactionService);
    }

    @Test
    void getReturnsTransaction() throws Exception {
        when(transactionService.get(TRANSACTION_ID, USER_ID)).thenReturn(lunch());

        mvc.perform(get("/api/transactions/99").with(asUser(USER_ID)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(99));
    }

    @Test
    void updatePassesEveryFieldAndReturns200() throws Exception {
        when(transactionService.update(TRANSACTION_ID, USER_ID, TO_ACCOUNT_ID, CATEGORY_ID, TransactionType.EXPENSE, AMOUNT, DATE, "lunch"))
                .thenReturn(lunch());

        mvc.perform(put("/api/transactions/99").with(asUser(USER_ID)).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"toAccountId": 43, "categoryId": 5, "type": "EXPENSE", "amount": 50.25,
                                 "date": "2026-12-01", "description": "lunch"}"""))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(99));
    }

    @Test
    void updateRejectsInvalidBody() throws Exception {
        mvc.perform(put("/api/transactions/99").with(asUser(USER_ID)).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"type\": \"EXPENSE\", \"amount\": -5, \"date\": \"2026-12-01\"}"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(transactionService);
    }

    @Test
    void deleteReturns204() throws Exception {
        mvc.perform(delete("/api/transactions/99").with(asUser(USER_ID))).andExpect(status().isNoContent());
        verify(transactionService).delete(TRANSACTION_ID, USER_ID);
    }

    @Test
    void listReadsPagingFromTheUrl() throws Exception {
        PageRequest secondPage = PageRequest.of(1, 2);
        when(transactionService.listForAccount(ACCOUNT_ID, USER_ID, secondPage))
                .thenReturn(new PageImpl<>(List.of(lunch()), secondPage, 3));

        mvc.perform(get("/api/transactions?accountId=42&page=1&size=2").with(asUser(USER_ID)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(99))
                .andExpect(jsonPath("$.page.number").value(1))
                .andExpect(jsonPath("$.page.totalElements").value(3))
                .andExpect(jsonPath("$.page.totalPages").value(2));
    }

    @Test
    void rangeReadsDatesFromTheUrl() throws Exception {
        when(transactionService.listForAccountBetween(ACCOUNT_ID, USER_ID, DATE, LocalDate.of(2026, 12, 31)))
                .thenReturn(List.of(lunch()));

        mvc.perform(get("/api/transactions/range?accountId=42&from=2026-12-01&to=2026-12-31")
                        .with(asUser(USER_ID)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(99));
    }

    @Test
    void rangeRejectsBadlyFormedDate() throws Exception {
        mvc.perform(get("/api/transactions/range?accountId=42&from=12/01/2026&to=2026-12-31")
                        .with(asUser(USER_ID)))
                .andExpect(status().isBadRequest());
    }
}
