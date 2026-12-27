package com.penuel.finance.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.IntStream;

import org.junit.jupiter.api.Test;

import com.penuel.finance.common.TooManyAttemptsException;

class LoginAttemptServiceTest {

    private static class TestClock extends Clock {
        private Instant now = Instant.parse("2026-01-01T00:00:00Z");

        @Override
        public Instant instant() {
            return now;
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }
    }

    private final TestClock clock = new TestClock();
    private final LoginAttemptService service = new LoginAttemptService(clock);

    private void fail(String username, String address, int times) {
        for (int i = 0; i < times; i++) {
            service.start(username, address);
        }
    }

    @Test
    void blocksTheSixthAttemptEvenWithDifferentCapitals() {
        fail("penny", "1.1.1.1", 5);

        assertThatThrownBy(() -> service.start(" PENNY ", "1.1.1.1"))
                .isInstanceOfSatisfying(TooManyAttemptsException.class,
                        ex -> assertThat(ex.getRetryAfter()).isEqualTo(Duration.ofMinutes(15)));
    }

    @Test
    void anotherAddressOrUsernameIsNotBlocked() {
        fail("penny", "1.1.1.1", 5);

        assertThatCode(() -> service.start("penny", "2.2.2.2")).doesNotThrowAnyException();
        assertThatCode(() -> service.start("other", "1.1.1.1")).doesNotThrowAnyException();
    }

    @Test
    void oneAddressCantTryManyUsernames() {
        for (int i = 0; i < 30; i++) {
            service.start("user" + i, "1.1.1.1");
        }

        assertThatThrownBy(() -> service.start("user30", "1.1.1.1")).isInstanceOf(TooManyAttemptsException.class);
    }

    @Test
    void retryingWhileBlockedDoesNotMakeTheWaitLonger() {
        fail("penny", "1.1.1.1", 5);
        clock.now = clock.now.plus(Duration.ofMinutes(14));
        assertThatThrownBy(() -> service.start("penny", "1.1.1.1")).isInstanceOf(TooManyAttemptsException.class);

        clock.now = clock.now.plus(Duration.ofMinutes(1));
        assertThatCode(() -> service.start("penny", "1.1.1.1")).doesNotThrowAnyException();
    }

    @Test
    void successfulLoginsNeverUseUpTheLimit() {
        assertThatCode(() -> {
            for (int i = 0; i < 100; i++) {
                service.start("penny", "1.1.1.1");
                service.succeeded("penny", "1.1.1.1");
            }
        }).doesNotThrowAnyException();
    }

    @Test
    void blocksTheEleventhSignUpFromOneAddressOnly() {
        for (int i = 0; i < 10; i++) {
            service.startSignUp("1.1.1.1");
        }

        assertThatThrownBy(() -> service.startSignUp("1.1.1.1"))
                .isInstanceOf(TooManyAttemptsException.class).hasMessageContaining("sign-up");
        assertThatCode(() -> service.startSignUp("2.2.2.2")).doesNotThrowAnyException();
        assertThatCode(() -> service.start("penny", "1.1.1.1")).doesNotThrowAnyException();
    }

    @Test
    void attemptsSentAtTheSameMomentAreAllCounted() {
        AtomicInteger allowed = new AtomicInteger();
        IntStream.range(0, 25).parallel().forEach(i -> {
            try {
                service.start("penny", "1.1.1.1");
                allowed.incrementAndGet();
            } catch (TooManyAttemptsException ex) {
                // expected after five
            }
        });
        assertThat(allowed).hasValue(5);
    }
}
