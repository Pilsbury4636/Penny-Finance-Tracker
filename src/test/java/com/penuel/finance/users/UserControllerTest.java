package com.penuel.finance.users;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(UserController.class)
class UserControllerTest {

    private static final Long USER_ID = 7L;

    @Autowired
    private MockMvc mvc;
    @MockitoBean
    private UserService userService;

    private static User penny() {
        User user = new User("penny", "penny@example.com");
        ReflectionTestUtils.setField(user, "id", USER_ID);
        return user;
    }

    @Test
    void registerNeedsNoHeaderAndReturns201() throws Exception {
        when(userService.register("penny", "penny@example.com")).thenReturn(penny());

        mvc.perform(post("/api/users").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\": \"penny\", \"email\": \"penny@example.com\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(7))
                .andExpect(jsonPath("$.username").value("penny"))
                .andExpect(jsonPath("$.email").value("penny@example.com"));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "{\"username\": \" \", \"email\": \"penny@example.com\"}",
            "{\"username\": \"penny\", \"email\": \"not-an-email\"}",
            "{\"username\": \"penny\"}"
    })
    void registerRejectsInvalidBody(String body) throws Exception {
        mvc.perform(post("/api/users").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(userService);
    }

    @Test
    void meReturnsTheUserInTheHeader() throws Exception {
        when(userService.getById(USER_ID)).thenReturn(penny());

        mvc.perform(get("/api/users/me").header("X-User-Id", USER_ID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("penny"));
    }

    @Test
    void meWithoutHeaderIs401() throws Exception {
        mvc.perform(get("/api/users/me")).andExpect(status().isUnauthorized());
    }
}
