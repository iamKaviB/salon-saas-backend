package com.salonsaas.shared.outbox;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface OutboxRepository extends JpaRepository<OutboxEntry, UUID> {

    @Query("""
            SELECT o FROM OutboxEntry o
            WHERE o.status = 'PENDING'
              AND o.nextAttemptAt <= :now
            ORDER BY o.nextAttemptAt
            LIMIT :limit
            """)
    List<OutboxEntry> findPendingEntries(@Param("now") Instant now, @Param("limit") int limit);
}
