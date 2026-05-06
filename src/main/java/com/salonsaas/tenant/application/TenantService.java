package com.salonsaas.tenant.application;

import com.salonsaas.tenant.api.dto.CreateTenantRequest;
import com.salonsaas.tenant.api.dto.TenantResponse;
import com.salonsaas.tenant.api.dto.UpdateTenantRequest;

import java.util.UUID;

public interface TenantService {

    TenantResponse create(CreateTenantRequest request);

    TenantResponse getById(UUID tenantId);

    TenantResponse getBySubdomain(String subdomain);

    TenantResponse updateTenant(UUID tenantId, UpdateTenantRequest request);

    boolean subdomainExists(String subdomain);
}
