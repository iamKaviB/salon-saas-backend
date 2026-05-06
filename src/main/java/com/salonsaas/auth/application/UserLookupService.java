package com.salonsaas.auth.application;

import com.salonsaas.auth.api.dto.UserResponse;

import java.util.UUID;

public interface UserLookupService {

    UserResponse findById(UUID userId, UUID tenantId);

    boolean existsByEmail(UUID tenantId, String email);
}
