package com.practicum.notifications.service;

import com.practicum.notifications.dto.Notification;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArraySet;

@Slf4j
@RequiredArgsConstructor
@Service
public class NotificationService {

    private final ConcurrentHashMap<UUID, Instant> processedEvents = new ConcurrentHashMap<>();
    private final Duration ttl = Duration.ofDays(10);

    @Scheduled(fixedRate = 60_000 * 60 * 24) // например, раз в минуту
    public void evictExpired() {
        Instant now = Instant.now();
        // removeIf в ConcurrentHashMap работает потокобезопасно и не блокирует всю мапу
        processedEvents.entrySet().removeIf(entry -> entry.getValue().isBefore(now));
    }

    public boolean tryRegister(UUID eventId) {
        Instant now = Instant.now();
        Instant expiresAt = now.plus(ttl);

        Instant existing = processedEvents.putIfAbsent(eventId, expiresAt);

        if (existing == null) {
            return true;
        }

        if (existing.isBefore(now)) {
            return processedEvents.replace(eventId, existing, expiresAt);
        }

        return false;
    }

    public void send(Notification n) {

        if(tryRegister(n.eventId())) {
            log.info(formatAction(n.time(), n.user(), n.action(), n.details(), n.result()));
        } else {
            log.warn("Duplicate registration attempt for notification with eventId = " + n.eventId());
        }
    }

    private static String formatAction (LocalDateTime time, String user, String action, String details, String result) {
        return String.format(
                "[%s] User: %s, Action: %s, Details: %s, Result: %s",
                time, user, action, details, result
        );
    }
}
