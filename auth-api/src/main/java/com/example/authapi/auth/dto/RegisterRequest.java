package com.example.authapi.auth.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** BCrypt only considers the first 72 bytes of a password, so longer input is rejected instead of silently truncated. */
public record RegisterRequest(
        @NotBlank @Email @Size(max = 320) String email, @NotBlank @Size(max = 72) String password) {
}
