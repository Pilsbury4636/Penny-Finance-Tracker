package com.penuel.finance.auth;

import java.time.Duration;
import java.time.Instant;

import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseCookie;
import org.springframework.security.oauth2.server.resource.web.BearerTokenResolver;
import org.springframework.security.oauth2.server.resource.web.DefaultBearerTokenResolver;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;
import org.springframework.security.web.util.matcher.OrRequestMatcher;
import org.springframework.security.web.util.matcher.RequestMatcher;
import org.springframework.web.util.WebUtils;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;

/**
 * Lets the website keep its login token in a cookie that JavaScript can't read. Apps keep sending the
 * token in the Authorization header.
 *
 * Browsers attach cookies by themselves, so another website could try to make requests as the user
 * (CSRF). The cookie therefore only counts when the request also has the X-Requested-With header. A
 * browser won't let another site add that header unless this server allows it with CORS, so never allow
 * unknown sites in a CORS setting.
 */
public class WebLoginCookie implements BearerTokenResolver {

    public static final String NAME = "finance_login";
    public static final String REQUIRED_HEADER = "X-Requested-With";

    /** An old cookie must not stop someone from logging in again, so these ignore it. */
    static final RequestMatcher PUBLIC_ENDPOINTS = new OrRequestMatcher(
            publicPost("/api/users"), publicPost("/api/auth/login"), publicPost("/api/auth/web-login"),
            publicPost("/api/auth/demo"));

    private final BearerTokenResolver authorizationHeader = new DefaultBearerTokenResolver();

    @Override
    public String resolve(HttpServletRequest request) {
        String token = authorizationHeader.resolve(request);
        if (token != null) {
            return token;
        }
        if (PUBLIC_ENDPOINTS.matches(request)
                || request.getHeader(REQUIRED_HEADER) == null) {
            return null;
        }
        Cookie cookie = WebUtils.getCookie(request, NAME);
        return cookie == null || cookie.getValue().isBlank() ? null : cookie.getValue();
    }

    private static RequestMatcher publicPost(String path) {
        return PathPatternRequestMatcher.withDefaults().matcher(HttpMethod.POST, path);
    }

    static ResponseCookie create(LoginResponse login) {
        return build(login.token(), Duration.between(Instant.now(), login.expiresAt()));
    }

    /** Tells the browser to delete the cookie. */
    static ResponseCookie remove() {
        return build("", Duration.ZERO);
    }

    private static ResponseCookie build(String value, Duration maxAge) {
        return ResponseCookie.from(NAME, value)
                .httpOnly(true)
                .secure(true)
                .sameSite("Strict")
                .path("/api")
                .maxAge(maxAge)
                .build();
    }
}
