package com.penuel.finance.users;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@WebMvcTest(UserController.class)
class UserControllerTest {

    private static final Long USER_ID = 7L;
    private static final String PASSWORD = "test-password-123";

    @Autowired
    private MockMvc mvc;
    @MockitoBean
    private UserService userService;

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
    void registerNeedsNoHeaderAndNeverReturnsThePassword() throws Exception {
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
    void meReturnsTheUserInTheHeader() throws Exception {
        when(userService.getById(USER_ID)).thenReturn(penny("penny@example.com"));

        mvc.perform(get("/api/users/me").header("X-User-Id", USER_ID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("penny"));
    }

    @Test
    void meWithoutHeaderIs401() throws Exception {
        mvc.perform(get("/api/users/me")).andExpect(status().isUnauthorized());
    }
}
