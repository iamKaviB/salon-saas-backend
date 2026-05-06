package com.salonsaas.shared.outbox;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

@Component
@RequiredArgsConstructor
@Slf4j
public class OutboxProcessor {

    private static final int BATCH_SIZE = 50;
    private static final Duration[] BACKOFF = {
            Duration.ofMinutes(1),
            Duration.ofMinutes(5),
            Duration.ofMinutes(15),
            Duration.ofHours(1),
            Duration.ofHours(1)
    };

    private final OutboxRepository outboxRepository;
    private final ApplicationEventPublisher eventPublisher;

    @Scheduled(fixedDelay = 5000)
    @Transactional
    public void process() {
        List<OutboxEntry> pending = outboxRepository.findPendingEntries(Instant.now(), BATCH_SIZE);
        if (pending.isEmpty()) return;

        log.debug("Processing {} outbox entries", pending.size());
        for (OutboxEntry entry : pending) {
            try {
                eventPublisher.publishEvent(new OutboxDispatchEvent(entry));
                entry.markProcessed();
                log.debug("Outbox entry dispatched: {}", entry.getId());
            } catch (Exception ex) {
                int attempt = entry.getAttempts();
                Duration delay = attempt < BACKOFF.length ? BACKOFF[attempt] : BACKOFF[BACKOFF.length - 1];
                entry.recordFailure(ex.getMessage(), Instant.now().plus(delay));
                log.warn("Outbox dispatch failed (attempt {}): {}", attempt + 1, ex.getMessage());
            }
        }
    }
}
