package com.penuel.finance.common;

import static com.penuel.finance.TestLogin.asUser;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import com.penuel.finance.WebTestConfig;

@WebMvcTest(CurrentUserIdResolverTest.ProbeController.class)
@Import({CurrentUserIdResolverTest.ProbeController.class, WebTestConfig.class})
class CurrentUserIdResolverTest {

    @RestController
    static class ProbeController {
        @GetMapping("/test/whoami")
        Long whoAmI(@CurrentUserId Long userId) {
            return userId;
        }
    }

    @Autowired
    private MockMvc mvc;

    @Test
    void passesTokenUserIdToController() throws Exception {
        mvc.perform(get("/test/whoami").with(asUser(7L)))
                .andExpect(status().isOk())
                .andExpect(content().string("7"));
    }

    @Test
    void ignoresTheOldUserIdHeader() throws Exception {
        mvc.perform(get("/test/whoami").header("X-User-Id", "8"))
                .andExpect(status().isUnauthorized());
        mvc.perform(get("/test/whoami").with(asUser(7L)).header("X-User-Id", "8"))
                .andExpect(content().string("7"));
    }
}
