package com.salonsaas.tenant.api.dto;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

public record TenantResponse(
        UUID id,
        String subdomain,
        String customDomain,
        String businessName,
        String planTier,
        String status,
        String timezone,
        String currency,
        Map<String, Object> settings,
        Instant createdAt
) {}
