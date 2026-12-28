package com.penuel.finance.users;

import java.util.Optional;
import java.util.UUID;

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
    private final String unknownUserHash;

    public UserService(UserRepository users, PasswordEncoder passwordEncoder) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.unknownUserHash = passwordEncoder.encode(UUID.randomUUID().toString());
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

    /** Creates a user for one visitor of the demo. Its password was thrown away, so it can't log in again. */
    @Transactional
    public User createDemoUser() {
        String username = "demo-" + UUID.randomUUID().toString().substring(0, 8);
        return users.save(User.demo(username, username + "@example.invalid", unknownUserHash));
    }

    @Transactional(readOnly = true)
    public User getById(Long id) {
        return users.findById(id)
                .orElseThrow(() -> new NotFoundException("User not found"));
    }

    @Transactional(readOnly = true)
    public User authenticate(String username, String password) {
        Optional<User> user = users.findByUsername(User.normalizeUsername(username));
        // Always check a hash, even for an unknown username. Otherwise the faster answer would reveal
        // which usernames exist.
        String hash = user.map(User::getPasswordHash).orElse(unknownUserHash);
        boolean passwordMatches = passwordEncoder.matches(password, hash);
        return user.filter(found -> passwordMatches)
                .orElseThrow(() -> new InvalidCredentialsException("Invalid username or password"));
    }
}
