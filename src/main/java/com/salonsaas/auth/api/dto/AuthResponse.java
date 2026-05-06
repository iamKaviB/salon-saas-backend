package com.salonsaas.auth.api.dto;

import java.util.UUID;

public record AuthResponse(
        String accessToken,
        String tokenType,
        long expiresIn,
        UUID userId,
        UUID tenantId,
        String email,
        String userType
) {
    public static AuthResponse of(String accessToken, long expiresInSeconds,
                                   UUID userId, UUID tenantId, String email, String userType) {
        return new AuthResponse(accessToken, "Bearer", expiresInSeconds, userId, tenantId, email, userType);
    }
}
