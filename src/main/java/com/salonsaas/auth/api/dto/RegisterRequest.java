package com.salonsaas.auth.api.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
        @NotBlank @Email String email,
        @NotBlank @Size(min = 8, max = 128) String password,
        @NotBlank @Size(max = 100) String firstName,
        @NotBlank @Size(max = 100) String lastName,
        @NotBlank @Size(max = 255) String businessName,
        @NotBlank @Pattern(
                regexp = "^[a-z0-9][a-z0-9-]*[a-z0-9]$",
                message = "subdomain must be lowercase letters, numbers, and hyphens only"
        )
        @Size(min = 2, max = 63)
        String subdomain
) {}
