package com.penuel.finance.auth;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static com.penuel.finance.TestLogin.asUser;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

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
import org.springframework.test.web.servlet.ResultActions;

import com.penuel.finance.WebTestConfig;
import com.penuel.finance.common.InvalidCredentialsException;
import com.penuel.finance.common.TooManyAttemptsException;
import com.penuel.finance.demo.DemoService;
import com.penuel.finance.users.User;
import com.penuel.finance.users.UserService;

@WebMvcTest(AuthController.class)
@Import(WebTestConfig.class)
class AuthControllerTest {

    private static final Long USER_ID = 7L;
    private static final String PASSWORD = "test-password-123";

    @Autowired
    private MockMvc mvc;
    @MockitoBean
    private UserService userService;
    @MockitoBean
    private TokenService tokenService;
    @MockitoBean
    private LoginAttemptService loginAttempts;
    @MockitoBean
    private DemoService demoService;

    private ResultActions login(String body) throws Exception {
        return mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(body));
    }

    @Test
    void loginReturnsATokenForTheUser() throws Exception {
        User user = new User("penny", "penny@example.com", "test-hash");
        ReflectionTestUtils.setField(user, "id", USER_ID);
        when(userService.authenticate("penny", PASSWORD)).thenReturn(user);
        when(tokenService.createToken(USER_ID))
                .thenReturn(new LoginResponse("signed-token", Instant.parse("2030-01-01T00:00:00Z")));

        login("{\"username\": \"penny\", \"password\": \"" + PASSWORD + "\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").value("signed-token"))
                .andExpect(jsonPath("$.expiresAt").value("2030-01-01T00:00:00Z"));
    }

    @Test
    void failedLoginIs401AndCreatesNoToken() throws Exception {
        when(userService.authenticate("penny", "wrong"))
                .thenThrow(new InvalidCredentialsException("Invalid username or password"));

        login("{\"username\": \"penny\", \"password\": \"wrong\"}")
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail").value("Invalid username or password"));
        verifyNoInteractions(tokenService);
        verify(loginAttempts, never()).succeeded(any(), any());
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "{}",
            "{\"username\": \" \", \"password\": \"test-password-123\"}",
            "{\"username\": \"penny\", \"password\": \"\"}"
    })
    void loginRejectsBlankValues(String body) throws Exception {
        login(body).andExpect(status().isBadRequest());
        verifyNoInteractions(userService, tokenService);
    }

    @Test
    void credentialsInTheUrlAreNotAccepted() throws Exception {
        mvc.perform(post("/api/auth/login?username=penny&password=" + PASSWORD))
                .andExpect(status().is4xxClientError());
        verifyNoInteractions(userService, tokenService);
    }

    @Test
    void tooManyAttemptsIs429AndSkipsThePasswordCheck() throws Exception {
        doThrow(new TooManyAttemptsException("Too many login attempts. Try again later.", Duration.ofSeconds(60)))
                .when(loginAttempts).start(any(), any());

        login("{\"username\": \"penny\", \"password\": \"" + PASSWORD + "\"}")
                .andExpect(status().isTooManyRequests())
                .andExpect(header().string("Retry-After", "61"));
        verify(userService, never()).authenticate(anyString(), anyString());
    }

    @Test
    void loginRejectsHugePassword() throws Exception {
        login("{\"username\": \"penny\", \"password\": \"" + "a".repeat(73) + "\"}")
                .andExpect(status().isBadRequest());
        verifyNoInteractions(userService, loginAttempts);
    }

    @Test
    void logoutCancelsOnlyThisToken() throws Exception {
        UUID session = UUID.randomUUID();

        mvc.perform(post("/api/auth/logout").with(jwt().jwt(token -> token.subject("7").jti(session.toString()))))
                .andExpect(status().isNoContent());
        verify(tokenService).cancel(session);
        verify(tokenService, never()).cancelAll(any());
    }

    @Test
    void logoutAllCancelsEveryTokenOfTheUser() throws Exception {
        mvc.perform(post("/api/auth/logout-all").with(asUser(USER_ID))).andExpect(status().isNoContent());
        verify(tokenService).cancelAll(USER_ID);
    }

    @Test
    void logoutNeedsALogin() throws Exception {
        mvc.perform(post("/api/auth/logout")).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/auth/logout-all")).andExpect(status().isUnauthorized());
        verifyNoInteractions(tokenService);
    }

    @Test
    void webLoginPutsTheTokenOnlyInAProtectedCookie() throws Exception {
        User user = new User("penny", "penny@example.com", "test-hash");
        ReflectionTestUtils.setField(user, "id", USER_ID);
        when(userService.authenticate("penny", PASSWORD)).thenReturn(user);
        when(tokenService.createToken(USER_ID))
                .thenReturn(new LoginResponse("signed-token", Instant.now().plusSeconds(3600)));

        mvc.perform(post("/api/auth/web-login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\": \"penny\", \"password\": \"" + PASSWORD + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("penny"))
                .andExpect(content().string(not(containsString("signed-token"))))
                .andExpect(cookie().value("finance_login", "signed-token"))
                .andExpect(cookie().httpOnly("finance_login", true))
                .andExpect(cookie().secure("finance_login", true))
                .andExpect(cookie().attribute("finance_login", "SameSite", "Strict"));
        verify(loginAttempts).succeeded(any(), any());
    }

    @Test
    void logoutDeletesTheCookie() throws Exception {
        mvc.perform(post("/api/auth/logout")
                        .with(jwt().jwt(token -> token.subject("7").jti(UUID.randomUUID().toString()))))
                .andExpect(cookie().maxAge("finance_login", 0));
    }

    @Test
    void demoLogsInWithTheCookieAndNeedsTheCustomHeader() throws Exception {
        User user = new User("demo-1", "demo-1@example.invalid", "test-hash");
        when(demoService.start()).thenReturn(
                new DemoService.Demo(user, new LoginResponse("signed-token", Instant.now().plusSeconds(3600))));

        mvc.perform(post("/api/auth/demo")).andExpect(status().is4xxClientError());
        verifyNoInteractions(demoService);

        mvc.perform(post("/api/auth/demo").header("X-Requested-With", "finance-web"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("demo-1"))
                .andExpect(content().string(not(containsString("signed-token"))))
                .andExpect(cookie().value("finance_login", "signed-token"));
    }

    @Test
    void tooManyDemosIs429AndCreatesNone() throws Exception {
        doThrow(new TooManyAttemptsException("Too many", Duration.ofMinutes(5))).when(loginAttempts).startSignUp(any());

        mvc.perform(post("/api/auth/demo").header("X-Requested-With", "finance-web"))
                .andExpect(status().isTooManyRequests());
        verifyNoInteractions(demoService);
    }
}
