package com.salonsaas.auth.events;

import com.salonsaas.shared.events.DomainEvent;

import java.time.Instant;
import java.util.UUID;

public record UserLoggedInEvent(
        UUID eventId,
        UUID tenantId,
        UUID userId,
        String email,
        Instant occurredAt
) implements DomainEvent {

    public static UserLoggedInEvent of(UUID tenantId, UUID userId, String email) {
        return new UserLoggedInEvent(UUID.randomUUID(), tenantId, userId, email, Instant.now());
    }

    @Override public UUID getEventId() { return eventId; }
    @Override public String getEventType() { return "user.logged_in"; }
    @Override public Instant getOccurredAt() { return occurredAt; }
    @Override public UUID getTenantId() { return tenantId; }
}
