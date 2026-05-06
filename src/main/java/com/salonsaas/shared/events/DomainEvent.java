package com.salonsaas.shared.events;

import java.time.Instant;
import java.util.UUID;

public interface DomainEvent {

    UUID getEventId();

    String getEventType();

    Instant getOccurredAt();

    UUID getTenantId();
}
