package com.retirement.controller.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * Request DTO for login.
 */
public record LoginRequest(
        @NotBlank(message = "Username is required")
        String username,

        @NotBlank(message = "Password is required")
        String password,

        boolean rememberMe
) {}
