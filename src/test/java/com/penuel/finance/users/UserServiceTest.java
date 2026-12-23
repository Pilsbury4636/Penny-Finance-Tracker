package com.penuel.finance.users;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

import com.penuel.finance.ServiceTest;
import com.penuel.finance.common.ConflictException;
import com.penuel.finance.common.NotFoundException;

class UserServiceTest extends ServiceTest {

    private static final Long UNKNOWN_ID = -1L;

    @Test
    void registerTrimsAndLowercases() {
        String name = uniqueUsername();

        User user = userService.register("  " + name.toUpperCase() + " ", " " + name.toUpperCase() + "@Example.com ");

        assertThat(user.getId()).isNotNull();
        assertThat(user.getUsername()).isEqualTo(name);
        assertThat(user.getEmail()).isEqualTo(name + "@example.com");
    }

    @Test
    void registerRejectsTakenUsernameInDifferentCase() {
        String name = uniqueUsername();
        userService.register(name, name + "@example.com");

        assertThatThrownBy(() -> userService.register(name.toUpperCase(), "other-" + name + "@example.com"))
                .isInstanceOf(ConflictException.class)
                .hasMessage("Username already exists");
    }

    @Test
    void registerRejectsTakenEmailInDifferentCase() {
        String name = uniqueUsername();
        userService.register(name, name + "@example.com");

        assertThatThrownBy(() -> userService.register(uniqueUsername(), name.toUpperCase() + "@EXAMPLE.com"))
                .isInstanceOf(ConflictException.class)
                .hasMessage("Email already exists");
    }

    @Test
    void registerRequiresUsernameAndEmail() {
        assertThatThrownBy(() -> userService.register(" ", "a@example.com"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> userService.register(uniqueUsername(), null))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void getByIdReturnsUserOrThrowsNotFound() {
        Long id = newUser();

        assertThat(userService.getById(id).getId()).isEqualTo(id);
        assertThatThrownBy(() -> userService.getById(UNKNOWN_ID)).isInstanceOf(NotFoundException.class);
    }
}
