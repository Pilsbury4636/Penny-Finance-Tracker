package com.penuel.finance.users;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.penuel.finance.ServiceTest;
import com.penuel.finance.common.ConflictException;
import com.penuel.finance.common.NotFoundException;

class UserServiceTest extends ServiceTest {

    private static final Long UNKNOWN_ID = -1L;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Test
    void registerTrimsAndLowercases() {
        String name = uniqueUsername();

        User user = userService.register("  " + name.toUpperCase() + " ", " " + name.toUpperCase() + "@Example.com ", PASSWORD);

        assertThat(user.getId()).isNotNull();
        assertThat(user.getUsername()).isEqualTo(name);
        assertThat(user.getEmail()).isEqualTo(name + "@example.com");
    }

    @Test
    void registerRejectsTakenUsernameInDifferentCase() {
        String name = uniqueUsername();
        userService.register(name, name + "@example.com", PASSWORD);

        assertThatThrownBy(() -> userService.register(name.toUpperCase(), "other-" + name + "@example.com", PASSWORD))
                .isInstanceOf(ConflictException.class)
                .hasMessage("Username already exists");
    }

    @Test
    void registerRejectsTakenEmailInDifferentCase() {
        String name = uniqueUsername();
        userService.register(name, name + "@example.com", PASSWORD);

        assertThatThrownBy(() -> userService.register(uniqueUsername(), name.toUpperCase() + "@EXAMPLE.com", PASSWORD))
                .isInstanceOf(ConflictException.class)
                .hasMessage("Email already exists");
    }

    @Test
    void registerRequiresUsernameAndEmail() {
        assertThatThrownBy(() -> userService.register(" ", "a@example.com", PASSWORD))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> userService.register(uniqueUsername(), null, PASSWORD))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void registerStoresHashInsteadOfPassword() {
        User user = userService.getById(newUser());

        assertThat(user.getPasswordHash()).doesNotContain(PASSWORD);
        assertThat(passwordEncoder.matches(PASSWORD, user.getPasswordHash())).isTrue();
        assertThat(passwordEncoder.matches("wrong-password-123", user.getPasswordHash())).isFalse();
    }

    @Test
    void registerRejectsUsernameTooShortAfterTrimming() {
        assertThatThrownBy(() -> userService.register("ab ", uniqueUsername() + "@example.com", PASSWORD))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Username must be at least 3 characters");
    }

    @Test
    void getByIdReturnsUserOrThrowsNotFound() {
        Long id = newUser();

        assertThat(userService.getById(id).getId()).isEqualTo(id);
        assertThatThrownBy(() -> userService.getById(UNKNOWN_ID)).isInstanceOf(NotFoundException.class);
    }
}
