package com.salonsaas.tenant.infrastructure;

import com.salonsaas.shared.exception.NotFoundException;
import com.salonsaas.tenant.api.dto.CreateTenantRequest;
import com.salonsaas.tenant.api.dto.TenantResponse;
import com.salonsaas.tenant.api.dto.UpdateTenantRequest;
import com.salonsaas.tenant.application.TenantService;
import com.salonsaas.tenant.domain.Tenant;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class TenantServiceImpl implements TenantService {

    private final TenantRepository tenantRepository;

    @Override
    @Transactional
    public TenantResponse create(CreateTenantRequest request) {
        Tenant tenant = Tenant.create(request.subdomain(), request.businessName());
        return toResponse(tenantRepository.save(tenant));
    }

    @Override
    @Transactional(readOnly = true)
    public boolean subdomainExists(String subdomain) {
        return tenantRepository.existsBySubdomain(subdomain);
    }

    @Override
    @Transactional(readOnly = true)
    public TenantResponse getById(UUID tenantId) {
        return tenantRepository.findById(tenantId)
                .map(this::toResponse)
                .orElseThrow(() -> new NotFoundException("Tenant", tenantId));
    }

    @Override
    @Transactional(readOnly = true)
    public TenantResponse getBySubdomain(String subdomain) {
        return tenantRepository.findBySubdomain(subdomain)
                .map(this::toResponse)
                .orElseThrow(() -> new NotFoundException("Tenant", subdomain));
    }

    @Override
    @Transactional
    public TenantResponse updateTenant(UUID tenantId, UpdateTenantRequest request) {
        Tenant tenant = tenantRepository.findById(tenantId)
                .orElseThrow(() -> new NotFoundException("Tenant", tenantId));
        tenant.updateSettings(request.businessName(), request.timezone(),
                request.currency(), request.settings());
        return toResponse(tenantRepository.save(tenant));
    }

    private TenantResponse toResponse(Tenant t) {
        return new TenantResponse(
                t.getId(), t.getSubdomain(), t.getCustomDomain(),
                t.getBusinessName(), t.getPlanTier().name(),
                t.getStatus().name(), t.getTimezone(), t.getCurrency(),
                t.getSettings(), t.getCreatedAt()
        );
    }
}
