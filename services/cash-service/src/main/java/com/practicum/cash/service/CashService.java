package com.practicum.cash.service;

import com.practicum.cash.client.AccountClient;
import com.practicum.cash.dto.CashInfo;
import com.practicum.cash.dto.CashRequest;
import com.practicum.cash.mapper.CashTransactionMapper;
import com.practicum.cash.model.OutboxEvent;
import com.practicum.cash.repository.CashTransactionRepository;
import com.practicum.cash.repository.OutboxRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.naming.ServiceUnavailableException;
import java.time.LocalDateTime;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class CashService {
    private final CashTransactionRepository repository;
    private final CashTransactionMapper mapper;
    private final OutboxRepository outboxRepository;
    private final AccountClient accountClient;

    @Transactional(rollbackFor = ServiceUnavailableException.class)
    public CashInfo cashEdit(CashRequest request) throws ServiceUnavailableException {
        repository.save(mapper.toEntity(request));

        var response = accountClient.cashEdit(request);
        if(response == null) {
            throw new ServiceUnavailableException("Сервис временно недоступен");
        }

        outboxRepository.save(OutboxEvent.builder()
                .eventId(UUID.randomUUID())
                .accountId(request.accountId())
                .action("CASH_" + request.action().name())
                .time(LocalDateTime.now())
                .details("Sum: " + request.amount()
                        + "; New balance: " + response.amount().toString())
                .result("SUCCESS")
                .build());

        return response;
    }
}
