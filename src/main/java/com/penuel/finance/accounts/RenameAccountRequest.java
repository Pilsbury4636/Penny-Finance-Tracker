package com.penuel.finance.accounts;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RenameAccountRequest(@NotBlank @Size(max = 100) String name) {
}