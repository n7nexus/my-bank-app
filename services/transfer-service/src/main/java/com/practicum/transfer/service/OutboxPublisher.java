package com.practicum.transfer.service;

import com.practicum.transfer.client.NotificationClient;
import com.practicum.transfer.dto.notification.Notification;
import com.practicum.transfer.mapper.OutboxMapper;
import com.practicum.transfer.model.OutboxEvent;
import com.practicum.transfer.model.OutboxStatus;
import com.practicum.transfer.repository.OutboxRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClientException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Component
@RequiredArgsConstructor
@Slf4j
public class OutboxPublisher {
    private static final int BATCH_SIZE = 50;
    private static final int LOCK_TTL_SECONDS = 60;

    private final OutboxRepository outboxRepo;
    private final NotificationClient notificationClient;
    private final OutboxMapper outboxMapper;

    private final String instanceId = UUID.randomUUID().toString();

    @Scheduled(fixedDelay = 2000)
    public void publishPendingEvents() {
        List<Long> ids = outboxRepo.lockNextBatch(instanceId, LOCK_TTL_SECONDS, BATCH_SIZE);
        if (ids.isEmpty()) return;

        log.debug("Locked {} outbox events for instance {}", ids.size(), instanceId);

        for (Long id : ids) {
            try {
                processOne(id);
            } catch (Exception ex) {
                log.warn("Failed to send outbox event {}: {}", id, ex.getMessage());
            }
        }
    }

    @Transactional(rollbackOn = WebClientException.class)
    protected void processOne(Long id) {
        OutboxEvent event = outboxRepo.findById(id)
                .orElseThrow(() -> new IllegalStateException("Outbox event " + id + " disappeared"));

        // защита от «чужого» захвата (на случай истечения TTL и перехвата другим подом)
        if (!instanceId.equals(event.getLockedBy())) {
            log.debug("Event {} re-locked by another instance, skip", id);
            return;
        }

        notificationClient.send(outboxMapper.toNotification(event));

        int updated = outboxRepo.markPublished(id, instanceId, LocalDateTime.now());
        if (updated == 0) {
            log.warn("Event {} was re-locked during send — result may be duplicated", id);
        }
    }
}
//    @Scheduled(fixedDelay = 2000) // Запуск каждые 2 секунды
//    @Transactional
//    public void publishPendingEvents() {
//        List<OutboxEvent> pending = outboxRepo.findPendingEvents();
//
//        for (OutboxEvent event : pending) {
//            notificationClient.send(outboxMapper.toNotification(event));
//            event.setStatus(OutboxStatus.PUBLISHED);
//            event.setProcessedAt(LocalDateTime.now());
//            outboxRepo.save(event);
//        }
//    }
//}
