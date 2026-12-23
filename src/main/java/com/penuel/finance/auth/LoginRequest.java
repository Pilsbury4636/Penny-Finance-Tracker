package com.penuel.finance.auth;

import jakarta.validation.constraints.NotBlank;

public record LoginRequest(
       @NotBlank String username,
       @NotBlank String password
){
}