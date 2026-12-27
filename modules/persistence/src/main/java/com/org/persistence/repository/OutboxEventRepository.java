package com.org.persistence.repository;

import com.org.domain.enums.OutboxEventStatus;
import com.org.persistence.entities.OutboxEvent;
import com.org.persistence.entities.OutboxEventEntity;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.awt.print.Pageable;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface OutboxEventRepository extends JpaRepository<OutboxEvent, UUID> {

    boolean existsByAggregateIdAndEventType(UUID aggregateId, String eventType);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT e FROM OutboxEvent e WHERE e.id = :id")
    Optional<OutboxEvent> findByIdForUpdate(@Param("id") UUID id);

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
