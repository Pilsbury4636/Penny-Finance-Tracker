package com.penuel.finance.auth;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.penuel.finance.common.TooManyAttemptsException;
import com.penuel.finance.users.User;

/**
 * Limits failed logins, so nobody can keep guessing passwords.
 *
 * Failures are counted per username and address together, so an attacker elsewhere can't lock the real
 * user out, and per address alone, so one address can't try many usernames. The counts live in memory:
 * they reset when the app restarts, and each server would keep its own.
 */
@Service
public class LoginAttemptService {

    static final int MAX_PER_USERNAME = 5;
    static final int MAX_PER_ADDRESS = 30;
    static final Duration WINDOW = Duration.ofMinutes(15);
    private static final int MAX_TRACKED = 100_000;

    /** The username is null when counting every attempt from an address. */
    private record Key(String username, String address) {
    }

    private record Attempts(int count, Instant windowEnd) {
    }

    private final Clock clock;
    // Forgets old entries by itself, so an attacker can't fill up the memory.
    private final Cache<Key, Attempts> attempts = Caffeine.newBuilder()
            .expireAfterWrite(WINDOW)
            .maximumSize(MAX_TRACKED)
            .build();

    @Autowired
    public LoginAttemptService() {
        this(Clock.systemUTC());
    }

    LoginAttemptService(Clock clock) {
        this.clock = clock;
    }

    /**
     * Call before checking the password. The attempt is counted here, not after the check, so many
     * guesses sent at the same moment can't slip past the limit.
     */
    public void start(String username, String address) {
        count(new Key(null, address), MAX_PER_ADDRESS);
        count(new Key(User.normalizeUsername(username), address), MAX_PER_USERNAME);
    }

    /** Call after a successful login, so only failures use up the limit. */
    public void succeeded(String username, String address) {
        attempts.invalidate(new Key(User.normalizeUsername(username), address));
        attempts.asMap().computeIfPresent(new Key(null, address),
                (key, old) -> new Attempts(old.count() - 1, old.windowEnd()));
    }

    private void count(Key key, int max) {
        Instant now = clock.instant();
        Attempts current = attempts.asMap().compute(key, (k, old) -> {
            if (old == null || !now.isBefore(old.windowEnd())) {
                return new Attempts(1, now.plus(WINDOW));
            }
            return new Attempts(Math.min(old.count() + 1, max + 1), old.windowEnd());
        });
        if (current.count() > max) {
            throw new TooManyAttemptsException("Too many login attempts. Try again later.",
                    Duration.between(now, current.windowEnd()));
        }
    }
}
