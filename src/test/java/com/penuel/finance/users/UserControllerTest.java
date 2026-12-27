package com.penuel.finance.users;

import static com.penuel.finance.TestLogin.asUser;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Duration;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import com.penuel.finance.WebTestConfig;
import com.penuel.finance.auth.LoginAttemptService;
import com.penuel.finance.common.TooManyAttemptsException;

@WebMvcTest(UserController.class)
@Import(WebTestConfig.class)
class UserControllerTest {

    private static final Long USER_ID = 7L;
    private static final String PASSWORD = "test-password-123";

    @Autowired
    private MockMvc mvc;
    @MockitoBean
    private UserService userService;
    @MockitoBean
    private LoginAttemptService attempts;

    private static User penny(String email) {
        User user = new User("penny", email, "test-hash");
        ReflectionTestUtils.setField(user, "id", USER_ID);
        return user;
    }

    private ResultActions register(String username, String email, String password) throws Exception {
        String body = "{\"username\": \"%s\", \"email\": \"%s\", \"password\": \"%s\"}"
                .formatted(username, email, password);
        return mvc.perform(post("/api/users").contentType(MediaType.APPLICATION_JSON).content(body));
    }

    @Test
    void tooManySignUpsIs429AndCreatesNoUser() throws Exception {
        doThrow(new TooManyAttemptsException("Too many sign-up attempts. Try again later.", Duration.ofSeconds(60)))
                .when(attempts).startSignUp(any());

        register("penny", "penny@example.com", PASSWORD).andExpect(status().isTooManyRequests());
        verifyNoInteractions(userService);
    }

    @Test
    void registerNeedsNoTokenAndNeverReturnsThePassword() throws Exception {
        when(userService.register("penny", "penny@example.com", PASSWORD)).thenReturn(penny("penny@example.com"));

        register("penny", "penny@example.com", PASSWORD)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(7))
                .andExpect(jsonPath("$.username").value("penny"))
                .andExpect(jsonPath("$.email").value("penny@example.com"))
                .andExpect(jsonPath("$.password").doesNotExist())
                .andExpect(jsonPath("$.passwordHash").doesNotExist());
    }

    @Test
    void registerAcceptsLongEmail() throws Exception {
        String email = "penny.with.a.rather.long.name@mail.example.com";
        when(userService.register("penny", email, PASSWORD)).thenReturn(penny(email));

        register("penny", email, PASSWORD).andExpect(status().isCreated());
    }

    @ParameterizedTest
    @CsvSource({
            "'   ', penny@example.com, test-password-123",
            "ab, penny@example.com, test-password-123",
            "penny, not-an-email, test-password-123",
            "penny, penny@example.com, too-short"
    })
    void registerRejectsInvalidValues(String username, String email, String password) throws Exception {
        register(username, email, password).andExpect(status().isBadRequest());
        verifyNoInteractions(userService);
    }

    @Test
    void registerRejectsMissingOrTooLongPassword() throws Exception {
        mvc.perform(post("/api/users").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\": \"penny\", \"email\": \"penny@example.com\"}"))
                .andExpect(status().isBadRequest());
        register("penny", "penny@example.com", "a".repeat(73)).andExpect(status().isBadRequest());
        verifyNoInteractions(userService);
    }

    @Test
    void meReturnsTheLoggedInUser() throws Exception {
        when(userService.getById(USER_ID)).thenReturn(penny("penny@example.com"));

        mvc.perform(get("/api/users/me").with(asUser(USER_ID)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("penny"));
    }

    @Test
    void meWithoutTokenIs401() throws Exception {
        mvc.perform(get("/api/users/me")).andExpect(status().isUnauthorized());
    }

    @Test
    void registerListsEveryInvalidFieldWithoutRepeatingThePassword() throws Exception {
        register("ab", "not-an-email", "too-short")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.length()").value(3))
                .andExpect(jsonPath("$.errors.username").value("must be 3 to 30 characters"))
                .andExpect(jsonPath("$.errors.email").value("must be a well-formed email address"))
                .andExpect(jsonPath("$.errors.password").value("must be 12 to 72 characters"))
                .andExpect(content().string(not(containsString("too-short"))));
    }
}
