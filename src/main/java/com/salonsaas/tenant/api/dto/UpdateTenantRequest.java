package com.salonsaas.tenant.api.dto;

import jakarta.validation.constraints.Size;

import java.util.Map;

public record UpdateTenantRequest(
        @Size(max = 255) String businessName,
        @Size(max = 50) String timezone,
        @Size(min = 3, max = 3) String currency,
        Map<String, Object> settings
) {}
