package com.salonsaas.tenant.api.dto;

import java.util.UUID;

public record PublicTenantResponse(
        UUID id,
        String subdomain,
        String businessName,
        String timezone,
        String currency
) {}
