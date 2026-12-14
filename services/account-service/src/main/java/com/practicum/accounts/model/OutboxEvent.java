package com.practicum.accounts.model;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Entity
@Table(name = "outbox",
        indexes = {
                @Index(name = "idx_outbox_status_locked_until", columnList = "status, locked_until")
        })
public class OutboxEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false, updatable = false)
    private Long id;

    @Column(name = "event_id", nullable = false, unique = true, updatable = false)
    private UUID eventId;

    private LocalDateTime time;
    @Column(name = "account_id")
    private String accountId;
    private String action;
    private String details;
    private String result;

    @Builder.Default
    @Enumerated(EnumType.STRING)
    private OutboxStatus status = OutboxStatus.PENDING;

    @Builder.Default
    @Column(name = "created_at", nullable = false)
    private final LocalDateTime createdAt = LocalDateTime.now();
    @Column(name = "processed_at")
    private LocalDateTime processedAt;

    @Column(name = "locked_by")
    private String lockedBy;
    @Column(name = "locked_until")
    private LocalDateTime lockedUntil;
    @Builder.Default
    @Column(name = "attempts", nullable = false)
    private int attempts = 0;
}

