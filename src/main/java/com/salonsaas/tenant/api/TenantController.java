package com.salonsaas.tenant.api;

import com.salonsaas.shared.exception.TenantMismatchException;
import com.salonsaas.shared.security.AuthenticatedUser;
import com.salonsaas.shared.security.CurrentUser;
import com.salonsaas.tenant.api.dto.TenantResponse;
import com.salonsaas.tenant.api.dto.UpdateTenantRequest;
import com.salonsaas.tenant.application.TenantService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.annotation.Secured;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/tenants")
@RequiredArgsConstructor
public class TenantController {

    private final TenantService tenantService;

    @GetMapping("/me")
    @Secured("ROLE_OWNER")
    public ResponseEntity<TenantResponse> getMyTenant(@CurrentUser AuthenticatedUser user) {
        return ResponseEntity.ok(tenantService.getById(user.tenantId()));
    }

    @PatchMapping("/me")
    @Secured("ROLE_OWNER")
    public ResponseEntity<TenantResponse> updateMyTenant(
            @CurrentUser AuthenticatedUser user,
            @Valid @RequestBody UpdateTenantRequest request
    ) {
        return ResponseEntity.ok(tenantService.updateTenant(user.tenantId(), request));
    }
}
