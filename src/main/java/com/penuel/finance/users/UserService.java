package com.penuel.finance.users;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.penuel.finance.common.ConflictException;
import com.penuel.finance.common.InvalidCredentialsException;
import com.penuel.finance.common.NotFoundException;

@Service
public class UserService {

    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository users, PasswordEncoder passwordEncoder) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public User register(String username, String email, String password) {
        String normalizedUsername = User.normalizeUsername(username);
        String normalizedEmail = User.normalizeEmail(email);
        if (normalizedUsername == null || normalizedUsername.isEmpty()) {
            throw new IllegalArgumentException("Username is required");
        }
        if (normalizedUsername.length() < 3) {
            throw new IllegalArgumentException("Username must be at least 3 characters");
        }
        if (normalizedEmail == null || normalizedEmail.isEmpty()) {
            throw new IllegalArgumentException("Email is required");
        }
        if (users.existsByUsername(normalizedUsername)) {
            throw new ConflictException("Username already exists");
        }
        if (users.existsByEmail(normalizedEmail)) {
            throw new ConflictException("Email already exists");
        }
        return users.save(new User(normalizedUsername, normalizedEmail, passwordEncoder.encode(password)));
    }

    @Transactional(readOnly = true)
    public User getById(Long id) {
        return users.findById(id)
                .orElseThrow(() -> new NotFoundException("User not found"));
    }

    @Transactional(readOnly = true)
    public User authenticate(String username, String password) {
        return users.findByUsername(User.normalizeUsername(username))
            .filter(user -> passwordEncoder.matches(password, user.getPasswordHash()))
            .orElseThrow(() -> new InvalidCredentialsException("Invalid username or password"));
    }
}
