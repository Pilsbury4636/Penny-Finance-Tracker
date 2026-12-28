package com.penuel.finance.users;

import java.time.Instant;

public record UserResponse(
    Long id,
    String username,
    String email,
    Instant createdAt,
    boolean demo
) {
    public static UserResponse from(User user){
        return new UserResponse(
            user.getId(),
            user.getUsername(),
            user.getEmail(),
            user.getCreatedAt(),
            user.isDemo());
    }
}