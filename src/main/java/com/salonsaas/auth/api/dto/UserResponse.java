package com.salonsaas.auth.api.dto;

import java.time.Instant;
import java.util.UUID;

public record UserResponse(
        UUID id,
        UUID tenantId,
        String email,
        String firstName,
        String lastName,
        String userType,
        boolean emailVerified,
        Instant lastLoginAt,
        Instant createdAt
) {}
