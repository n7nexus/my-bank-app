package com.practicum.accounts.service;

import com.practicum.accounts.dto.cash.CashInfo;
import com.practicum.accounts.model.Operation;
import com.practicum.accounts.model.OperationId;
import com.practicum.accounts.model.OperationInfo;
import com.practicum.accounts.model.OperationType;
import com.practicum.accounts.repository.OperationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import tools.jackson.databind.json.JsonMapper;

import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class OperationWriter {

    private final OperationRepository repository;
    private final JsonMapper mapper;

    public void writeOperation(String uuid, String originatorId, OperationType type, String result, int requestHash) {
        repository.save(
                Operation.builder()
                        .id(new OperationId(uuid, originatorId))
                        .type(type)
                        .resultJson(result)
                        .requestHash(requestHash)
                        .build()
        );
    }

    public Optional<OperationInfo> getOperationResult(String uuid, String originatorId) {
        var operation = repository.findById(new OperationId(uuid, originatorId));
        return operation.map(v -> new OperationInfo(
                    v.getRequestHash(),
                    mapper.readValue(v.getResultJson(), CashInfo.class)
                )
        );
    }

}
