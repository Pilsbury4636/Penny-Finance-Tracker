package com.penuel.finance.users;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RegisterUserRequest(
    @NotBlank @Size(min = 3, max = 30, message = "must be 3 to 30 characters") String username,
    @NotBlank @Email @Size(max = 255) String email,
    @NotBlank @Size(min = 12, max = 72, message = "must be 12 to 72 characters") String password
) {
}
