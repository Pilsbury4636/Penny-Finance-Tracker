package com.penuel.finance;

import java.util.concurrent.atomic.AtomicInteger;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

import com.penuel.finance.users.UserService;

/**
 * Base class for service tests. Starts the app against a throwaway Postgres in Docker,
 * never the development database. Tests share that database, so each one creates its own users.
 */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
public abstract class ServiceTest {

    protected static final String PASSWORD = "test-password-123";

    private static final AtomicInteger COUNTER = new AtomicInteger();

    @Autowired
    protected UserService userService;

    protected static String uniqueUsername() {
        return "user" + COUNTER.incrementAndGet();
    }

    protected Long newUser() {
        String username = uniqueUsername();
        return userService.register(username, username + "@example.com", PASSWORD).getId();
    }
}
