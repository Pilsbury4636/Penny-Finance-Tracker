package com.penuel.finance.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

import com.penuel.finance.WebTestConfig;
import com.penuel.finance.common.CurrentUserId;

import jakarta.servlet.http.Cookie;

/** Uses real signed tokens, so the signature and expiry checks really run. */
@WebMvcTest(SecurityConfigTest.ProbeController.class)
@Import({SecurityConfigTest.ProbeController.class, WebTestConfig.class, TokenService.class})
class SecurityConfigTest {

    private static final Long USER_ID = 7L;

    @RestController
    static class ProbeController {
        @GetMapping("/test/whoami")
        Long whoAmI(@CurrentUserId Long userId) {
            return userId;
        }

        @PostMapping({"/api/users", "/api/auth/login", "/api/auth/web-login", "/test/private"})
        String post() {
            return "ok";
        }
    }

    @Autowired
    private MockMvc mvc;
    @Autowired
    private TokenService tokens;
    @Autowired
    private JwtEncoder encoder;
    @Autowired
    private LoginSessionRepository sessions;

    @BeforeEach
    void everySessionIsActive() {
        reset(sessions);
        when(sessions.save(any())).thenAnswer(call -> call.getArgument(0));
        when(sessions.existsById(any())).thenReturn(true);
    }

    private ResultActions whoAmI(String token) throws Exception {
        return mvc.perform(get("/test/whoami").header("Authorization", "Bearer " + token));
    }

    private static String base64Url(String text) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(text.getBytes());
    }

    @Test
    void createdTokenLogsTheUserIn() throws Exception {
        LoginResponse login = tokens.createToken(USER_ID);

        assertThat(login.expiresAt()).isBetween(Instant.now().plusSeconds(3500), Instant.now().plusSeconds(3600));
        whoAmI(login.token()).andExpect(status().isOk()).andExpect(content().string("7"));
    }

    @Test
    void missingTokenIs401ProblemDetail() throws Exception {
        mvc.perform(get("/test/whoami"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().exists("WWW-Authenticate"))
                .andExpect(content().contentType("application/problem+json"))
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.detail").value("A valid login token is required"));
    }

    @Test
    void onlyRegisterAndLoginArePublic() throws Exception {
        mvc.perform(post("/api/users")).andExpect(status().isOk());
        mvc.perform(post("/api/auth/login")).andExpect(status().isOk());
        mvc.perform(post("/test/private")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/users/me")).andExpect(status().isUnauthorized());
    }

    @Test
    void changedUserIdIsRejected() throws Exception {
        String[] parts = tokens.createToken(USER_ID).token().split("\\.");
        String payload = new String(Base64.getUrlDecoder().decode(parts[1]));
        String changed = payload.replace("\"sub\":\"7\"", "\"sub\":\"8\"");
        assertThat(changed).isNotEqualTo(payload);

        whoAmI(parts[0] + "." + base64Url(changed) + "." + parts[2]).andExpect(status().isUnauthorized());
    }

    @Test
    void unsignedTokenIsRejected() throws Exception {
        long expiry = Instant.now().plusSeconds(3600).getEpochSecond();
        String token = base64Url("{\"alg\":\"none\"}") + "."
                + base64Url("{\"sub\":\"7\",\"exp\":" + expiry + "}") + ".";

        whoAmI(token).andExpect(status().isUnauthorized());
    }

    @Test
    void tokenSignedWithAnotherKeyIsRejected() throws Exception {
        SecurityConfig config = new SecurityConfig();
        TokenService stranger = new TokenService(config.jwtEncoder(config.jwtKey("")), sessions, Duration.ofHours(1));

        whoAmI(stranger.createToken(USER_ID).token()).andExpect(status().isUnauthorized());
    }

    @Test
    void expiredTokenIsRejected() throws Exception {
        // Spring allows 60 seconds of clock difference, so a token must be older than that to be refused.
        Instant issued = Instant.now().minusSeconds(3600);
        var claims = JwtClaimsSet.builder()
                .id(UUID.randomUUID().toString()).subject("7").issuedAt(issued).expiresAt(issued.plusSeconds(1800)).build();
        var header = JwsHeader.with(MacAlgorithm.HS256).build();
        String token = encoder.encode(
                JwtEncoderParameters.from(header, claims)).getTokenValue();

        whoAmI(token).andExpect(status().isUnauthorized());
    }

    @Test
    void weakOrMalformedSecretStopsTheApp() {
        SecurityConfig config = new SecurityConfig();

        assertThatThrownBy(() -> config.jwtKey("c2hvcnQ=")).isInstanceOf(IllegalStateException.class)
                .hasMessage("JWT_SECRET must be at least 32 bytes");
        assertThatThrownBy(() -> config.jwtKey("not base64!")).isInstanceOf(IllegalStateException.class)
                .hasMessage("JWT_SECRET must be Base64");
    }

    @Test
    void cancelledTokenIsRejected() throws Exception {
        String token = tokens.createToken(USER_ID).token();
        when(sessions.existsById(any())).thenReturn(false);

        whoAmI(token).andExpect(status().isUnauthorized());
    }

    private Cookie loginCookie() {
        return new Cookie(WebLoginCookie.NAME, tokens.createToken(USER_ID).token());
    }

    @Test
    void cookieLogsTheUserInOnlyWithTheCustomHeader() throws Exception {
        mvc.perform(get("/test/whoami").cookie(loginCookie()).header("X-Requested-With", "finance-web"))
                .andExpect(status().isOk()).andExpect(content().string("7"));
        mvc.perform(get("/test/whoami").cookie(loginCookie())).andExpect(status().isUnauthorized());
        mvc.perform(post("/test/private").cookie(loginCookie())).andExpect(status().isUnauthorized());
    }

    @Test
    void anOldCookieDoesNotBlockLoginOrRegister() throws Exception {
        when(sessions.existsById(any())).thenReturn(false);

        for (String path : new String[] {"/api/users", "/api/auth/login", "/api/auth/web-login"}) {
            mvc.perform(post(path).cookie(loginCookie()).header("X-Requested-With", "finance-web"))
                    .andExpect(status().isOk());
        }
    }

    @Test
    void otherWebsitesGetNoPermissionToSendTheHeader() throws Exception {
        mvc.perform(options("/test/private").header("Origin", "https://evil.example")
                        .header("Access-Control-Request-Method", "POST")
                        .header("Access-Control-Request-Headers", "x-requested-with"))
                .andExpect(header().doesNotExist("Access-Control-Allow-Origin"));
    }
}
