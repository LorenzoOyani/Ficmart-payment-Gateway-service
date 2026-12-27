package com.org.infrastructure.outbox;

import com.org.persistence.entities.OutboxEvent;
import com.org.persistence.entities.WebHookOutbox;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface WebhookOutboxRepository extends JpaRepository<WebHookOutbox, UUID> {


    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query(
            "SELECT w FROM OutboxEvent w WHERE w.id = :id"
    )
    Optional<OutboxEvent> findByIdForUpdate(@Param("id") UUID id);


    @Query(
            """
        
"""
    )
    void insertIfAbsent(
            UUID uuid,
            String provider,
            String deduplicationKey,
            String eventType,
            String deduplicationKey1,
            String transactionReference,
            String rawPayload);


    @Query(value = """
             SELECT id
                FROM outbox_events
                WHERE
                    (status = 'PENDING' AND available_at <= :now)
                    OR
                    (status = 'PROCESSING' AND locked_until <= :now)
                ORDER BY available_at, created_at
                LIMIT 1
                FOR UPDATE SKIP LOCKED
            """, nativeQuery = true)
    Optional<UUID> findNextEventIdToClaim(@Param("now") java.time.Instant now);
}