package com.salonsaas.tenant.events;

import com.salonsaas.shared.events.DomainEvent;

import java.time.Instant;
import java.util.UUID;

public record TenantCreatedEvent(
        UUID eventId,
        UUID tenantId,
        String subdomain,
        String businessName,
        Instant occurredAt
) implements DomainEvent {

    public static TenantCreatedEvent of(UUID tenantId, String subdomain, String businessName) {
        return new TenantCreatedEvent(UUID.randomUUID(), tenantId, subdomain, businessName, Instant.now());
    }

    @Override public UUID getEventId() { return eventId; }
    @Override public String getEventType() { return "tenant.created"; }
    @Override public Instant getOccurredAt() { return occurredAt; }
    @Override public UUID getTenantId() { return tenantId; }
}
