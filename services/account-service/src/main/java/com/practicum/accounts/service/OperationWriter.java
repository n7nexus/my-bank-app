package com.practicum.accounts.service;

import com.practicum.accounts.dto.cash.CashInfo;
import com.practicum.accounts.model.Operation;
import com.practicum.accounts.model.OperationId;
import com.practicum.accounts.model.OperationInfo;
import com.practicum.accounts.model.OperationType;
import com.practicum.accounts.repository.OperationRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class OperationWriter {

    private final OperationRepository repository;
    private final JsonMapper mapper;

    @PersistenceContext
    private EntityManager entityManager;

    public boolean tryRegister(String uuid, String originatorId, OperationType type, BigDecimal amount) {
        var existing = repository.findById(new OperationId(uuid, originatorId));
        if (existing.isPresent()) {
            return false;
        }

        repository.saveAndFlush(
                Operation.builder()
                        .id(new OperationId(uuid, originatorId))
                        .type(type)
                        .amount(amount)
                        .resultJson(null)
                        .build()
        );
        return true;
    }

    public void complete(String uuid, String originatorId, String result) {
        repository.complete(new OperationId(uuid, originatorId), result);
    }

    public void writeOperation(String uuid, String originatorId, OperationType type, BigDecimal amount, String result) {
        repository.save(
                Operation.builder()
                        .id(new OperationId(uuid, originatorId))
                        .type(type)
                        .resultJson(result)
                        .amount(amount)
                        .build()
        );
    }

    public Optional<OperationInfo> getOperationResult(String uuid, String originatorId) {
        var operation = repository.findById(new OperationId(uuid, originatorId));
        return operation.map(v -> new OperationInfo(
                    v.getType(),
                    v.getAmount(),
                    v.getResultJson() != null
                            ? Optional.of(mapper.readValue(v.getResultJson(), CashInfo.class))
                            : Optional.empty()
                )
        );
    }

}
