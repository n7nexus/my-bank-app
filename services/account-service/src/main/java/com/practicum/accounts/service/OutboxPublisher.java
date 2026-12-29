package com.practicum.accounts.service;

import com.practicum.accounts.client.NotificationClient;
import com.practicum.accounts.mapper.OutboxMapper;
import com.practicum.accounts.model.OutboxEvent;
import com.practicum.accounts.model.OutboxStatus;
import com.practicum.accounts.repository.OutboxRepository;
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

    private final NotificationClient notificationClient;
    private final OutboxMapper outboxMapper;

    private final OutboxTxService outboxTxService;

    private final String instanceId = UUID.randomUUID().toString();

    @Scheduled(fixedDelay = 2000)
    public void publishPendingEvents() {
        //Шаг 1: атомарно захватить батч
        List<OutboxEvent> batch = outboxTxService.claimBatch(instanceId);
        if (batch.isEmpty()) return;

        log.debug("Claimed {} outbox events for instance {}", batch.size(), instanceId);

        for (OutboxEvent event : batch) {
            try {
                // Шаг 2: отправка вне транзакции
                notificationClient.send(outboxMapper.toNotification(event));
                // Шаг 3: успех — короткая транзакция
                outboxTxService.markPublished(event.getId(), instanceId);
            } catch (Exception ex) {
                log.warn("Failed to send outbox event {}: {}", event.getId(), ex.getMessage());
            }
        }
    }

}
