package com.penuel.finance;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;

import org.springframework.test.web.servlet.request.RequestPostProcessor;

/** Makes a MockMvc request as a logged-in user, without needing a real token. */
public final class TestLogin {

    private TestLogin() {
    }

    public static RequestPostProcessor asUser(Long userId) {
        return jwt().jwt(token -> token.subject(userId.toString()));
    }
}
