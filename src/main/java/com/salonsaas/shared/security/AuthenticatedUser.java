package com.salonsaas.shared.security;

import java.util.UUID;

public record AuthenticatedUser(
        UUID userId,
        UUID tenantId,
        String email,
        String userType
) {}
