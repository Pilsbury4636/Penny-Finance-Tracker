package com.penuel.finance.common;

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

@WebMvcTest(CurrentUserIdResolverTest.ProbeController.class)
@Import(CurrentUserIdResolverTest.ProbeController.class)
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
    void passesHeaderValueToController() throws Exception {
        mvc.perform(get("/test/whoami").header(CurrentUserIdResolver.HEADER, "7"))
                .andExpect(status().isOk())
                .andExpect(content().string("7"));
    }

    @Test
    void missingHeaderIsUnauthorized() throws Exception {
        mvc.perform(get("/test/whoami"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void nonNumericHeaderIsUnauthorized() throws Exception {
        mvc.perform(get("/test/whoami").header(CurrentUserIdResolver.HEADER, "abc"))
                .andExpect(status().isUnauthorized());
    }
}
