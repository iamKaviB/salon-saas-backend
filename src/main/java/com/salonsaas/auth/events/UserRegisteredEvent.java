package com.salonsaas.auth.events;

import com.salonsaas.shared.events.DomainEvent;

import java.time.Instant;
import java.util.UUID;

public record UserRegisteredEvent(
        UUID eventId,
        UUID tenantId,
        UUID userId,
        String email,
        String userType,
        Instant occurredAt
) implements DomainEvent {

    public static UserRegisteredEvent of(UUID tenantId, UUID userId, String email, String userType) {
        return new UserRegisteredEvent(UUID.randomUUID(), tenantId, userId, email, userType, Instant.now());
    }

    @Override public UUID getEventId() { return eventId; }
    @Override public String getEventType() { return "user.registered"; }
    @Override public Instant getOccurredAt() { return occurredAt; }
    @Override public UUID getTenantId() { return tenantId; }
}
