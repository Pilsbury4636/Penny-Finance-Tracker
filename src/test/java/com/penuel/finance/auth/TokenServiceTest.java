package com.penuel.finance.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;

import com.penuel.finance.ServiceTest;

/** Checks cancelling against a real database. */
class TokenServiceTest extends ServiceTest {

    @Autowired
    private TokenService tokens;
    @Autowired
    private LoginSessionRepository sessions;
    @Autowired
    private JwtDecoder decoder;

    private void assertCancelled(String token) {
        assertThatThrownBy(() -> decoder.decode(token)).isInstanceOf(JwtException.class);
    }

    @Test
    void cancelStopsOnlyThatToken() {
        Long user = newUser();
        String phone = tokens.createToken(user).token();
        String laptop = tokens.createToken(user).token();

        tokens.cancel(UUID.fromString(decoder.decode(phone).getId()));

        assertCancelled(phone);
        assertThat(decoder.decode(laptop).getSubject()).isEqualTo(user.toString());
    }

    @Test
    void cancelAllStopsEveryTokenOfThatUserOnly() {
        Long user = newUser();
        String phone = tokens.createToken(user).token();
        String laptop = tokens.createToken(user).token();
        String someoneElse = tokens.createToken(newUser()).token();

        tokens.cancelAll(user);

        assertCancelled(phone);
        assertCancelled(laptop);
        assertThat(decoder.decode(someoneElse)).isNotNull();
    }

    @Test
    void loggingInRemovesExpiredSessions() {
        Long user = newUser();
        UUID old = UUID.randomUUID();
        sessions.save(new LoginSession(old, user, Instant.now().minusSeconds(3600)));

        tokens.createToken(user);

        assertThat(sessions.existsById(old)).isFalse();
    }
}
