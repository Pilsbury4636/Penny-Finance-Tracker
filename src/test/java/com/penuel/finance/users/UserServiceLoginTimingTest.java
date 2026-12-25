package com.penuel.finance.users;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.penuel.finance.common.InvalidCredentialsException;

class UserServiceLoginTimingTest {

    /** Without this check, unknown usernames would be answered faster, revealing which ones exist. */
    @Test
    void unknownUsernameStillChecksAPasswordHash() {
        UserRepository users = mock(UserRepository.class);
        PasswordEncoder encoder = mock(PasswordEncoder.class);
        when(encoder.encode(any())).thenReturn("unknown-user-hash");
        // Even a match must not log anyone in, because there is no user.
        when(encoder.matches(any(), any())).thenReturn(true);
        when(users.findByUsername("nobody")).thenReturn(Optional.empty());
        UserService service = new UserService(users, encoder);

        assertThatThrownBy(() -> service.authenticate("nobody", "some-password"))
                .isInstanceOf(InvalidCredentialsException.class);
        verify(encoder).matches(eq("some-password"), eq("unknown-user-hash"));
    }
}
