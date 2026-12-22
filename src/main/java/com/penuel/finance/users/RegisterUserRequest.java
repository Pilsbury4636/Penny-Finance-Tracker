package com.penuel.finance.users;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.Email;

public record RegisterUserRequest(@NotBlank @Size(max = 30) String username, 
@NotBlank @Email @Size(max = 255) String email) {
}
