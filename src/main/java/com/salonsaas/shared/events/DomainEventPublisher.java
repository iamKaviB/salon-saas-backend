package com.salonsaas.shared.events;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.salonsaas.shared.outbox.OutboxEntry;
import com.salonsaas.shared.outbox.OutboxRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@Slf4j
public class DomainEventPublisher {

    private final OutboxRepository outboxRepository;
    private final ObjectMapper objectMapper;

    @Transactional(propagation = Propagation.MANDATORY)
    public void publish(DomainEvent event, String aggregateType, String aggregateId) {
        try {
            String payload = objectMapper.writeValueAsString(event);
            OutboxEntry entry = OutboxEntry.create(
                    event.getTenantId(),
                    aggregateType,
                    aggregateId,
                    event.getEventType(),
                    payload
            );
            outboxRepository.save(entry);
            log.debug("Outbox entry queued: {} / {}", event.getEventType(), event.getEventId());
        } catch (Exception e) {
            throw new RuntimeException("Failed to serialize domain event: " + event.getEventType(), e);
        }
    }
}
