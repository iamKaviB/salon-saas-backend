package com.salonsaas.tenant.api;

import com.salonsaas.tenant.api.dto.PublicTenantResponse;
import com.salonsaas.tenant.api.dto.TenantResponse;
import com.salonsaas.tenant.application.TenantService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/public/tenants")
@RequiredArgsConstructor
public class PublicTenantController {

    private final TenantService tenantService;

    @GetMapping("/by-subdomain/{subdomain}")
    public ResponseEntity<PublicTenantResponse> getBySubdomain(@PathVariable String subdomain) {
        TenantResponse full = tenantService.getBySubdomain(subdomain);
        PublicTenantResponse response = new PublicTenantResponse(
                full.id(), full.subdomain(), full.businessName(),
                full.timezone(), full.currency()
        );
        return ResponseEntity.ok(response);
    }
}
