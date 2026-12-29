package com.practicum.accounts.repository;

import com.practicum.accounts.model.OutboxEvent;
import com.practicum.accounts.model.OutboxStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface OutboxRepository extends JpaRepository<OutboxEvent, Long> {

    @Query(value = """
        WITH candidates AS (
            SELECT id
            FROM outbox
            WHERE status = 'PENDING'
               OR (status = 'PROCESSING' AND locked_until < now())
            ORDER BY created_at
            LIMIT :limit
            FOR UPDATE SKIP LOCKED
        )
        UPDATE outbox o
        SET status       = 'PROCESSING',
            locked_by    = :instanceId,
            locked_until = now() + (:lockTtlSeconds * interval '1 second'),
            attempts     = o.attempts + 1
        FROM candidates c
        WHERE o.id = c.id
        RETURNING o.id
        """, nativeQuery = true)
    List<Long> lockNextBatch(@Param("instanceId") String instanceId,
                             @Param("lockTtlSeconds") int lockTtlSeconds,
                             @Param("limit") int limit);

    @Modifying
    @Query("""
        UPDATE OutboxEvent e
        SET e.status = com.practicum.accounts.model.OutboxStatus.PUBLISHED,
            e.processedAt = :now,
            e.lockedBy = null,
            e.lockedUntil = null
        WHERE e.id = :id AND e.lockedBy = :instanceId
        """)
    int markPublished(@Param("id") Long id,
                      @Param("instanceId") String instanceId,
                      @Param("now") LocalDateTime now);

    List<OutboxEvent> findByStatus(OutboxStatus status);
    default List<OutboxEvent> findPendingEvents() {
        return findByStatus(OutboxStatus.PENDING);
    }
}

