package com.practicum.transfer.service;

import com.practicum.transfer.model.OutboxEvent;
import com.practicum.transfer.repository.OutboxRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class OutboxTxService {

    private static final int BATCH_SIZE = 50;
    private static final int LOCK_TTL_SECONDS = 60;

    private final OutboxRepository outboxRepo;

    @Transactional
    public List<OutboxEvent> claimBatch(String instanceId) {
        List<Long> ids = outboxRepo.lockNextBatch(instanceId, LOCK_TTL_SECONDS, BATCH_SIZE);

        if (ids.isEmpty()) {
            return List.of();
        }

        return outboxRepo.findAllById(ids);
    }

    @Transactional
    public boolean markPublished(Long id, String instanceId) {
        int updated = outboxRepo.markPublished(id, instanceId, LocalDateTime.now());
        if (updated == 0) {
            log.warn("Event {} was re-locked during send — possible duplicate", id);
            return false;
        }
        return true;
    }
}
