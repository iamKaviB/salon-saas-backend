package com.salonsaas.shared.tenant;

import org.slf4j.MDC;

import java.util.UUID;

public final class TenantContext {

    private static final ThreadLocal<UUID> CURRENT = new ThreadLocal<>();
    private static final String MDC_KEY = "tenantId";

    private TenantContext() {}

    public static void setCurrent(UUID tenantId) {
        CURRENT.set(tenantId);
        if (tenantId != null) {
            MDC.put(MDC_KEY, tenantId.toString());
        } else {
            MDC.remove(MDC_KEY);
        }
    }

    public static UUID getCurrent() {
        return CURRENT.get();
    }

    public static UUID requireCurrent() {
        UUID id = CURRENT.get();
        if (id == null) {
            throw new IllegalStateException("No tenant in context — request must pass through TenantContextFilter");
        }
        return id;
    }

    public static void clear() {
        CURRENT.remove();
        MDC.remove(MDC_KEY);
    }
}
