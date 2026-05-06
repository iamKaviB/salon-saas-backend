package com.salonsaas.shared.tenant;

import jakarta.persistence.EntityManager;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.lang.NonNull;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.UUID;

/**
 * Sets the PostgreSQL session variable app.tenant_id so that RLS policies activate
 * for the duration of each request.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class TenantInterceptor implements HandlerInterceptor {

    private final EntityManager entityManager;

    @Override
    public boolean preHandle(
            @NonNull HttpServletRequest request,
            @NonNull HttpServletResponse response,
            @NonNull Object handler
    ) {
        UUID tenantId = TenantContext.getCurrent();
        if (tenantId != null) {
            entityManager.createNativeQuery(
                    "SELECT set_config('app.tenant_id', :tenantId, true)"
            ).setParameter("tenantId", tenantId.toString()).getSingleResult();
            log.debug("RLS session var set for tenant {}", tenantId);
        }
        return true;
    }
}
