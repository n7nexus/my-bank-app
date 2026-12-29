package com.practicum.accounts.service;

import com.practicum.accounts.dto.account.AccountInfo;
import com.practicum.accounts.dto.account.AccountShortInfo;
import com.practicum.accounts.dto.account.AccountUpdateInfo;
import com.practicum.accounts.dto.cash.CashInfo;
import com.practicum.accounts.dto.cash.CashRequest;
import com.practicum.accounts.dto.transfer.TransferRequest;
import com.practicum.accounts.exception.*;
import com.practicum.accounts.mapper.AccountMapper;
import com.practicum.accounts.mapper.CashActionMapper;
import com.practicum.accounts.model.OperationType;
import com.practicum.accounts.model.OutboxEvent;
import com.practicum.accounts.repository.AccountRepository;
import com.practicum.accounts.repository.OutboxRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class AccountService {

    private final AccountRepository repository;
    private final OutboxRepository outboxRepository;
    private final AccountMapper mapper;
    private final JsonMapper jsonMapper;

    private final OperationWriter operationWriter;

    private final MoneyService moneyService;

    private final CashActionMapper cashActionMapper;

    @Transactional(isolation = Isolation.SERIALIZABLE)
    public AccountInfo createOrUpdateAccount(String accountId, AccountUpdateInfo accountInfo) {
        var account = repository.getAccountByAccountId(accountId);
        if(account == null) {
            account = mapper.toEntity(accountId, accountInfo);
        } else {
            mapper.updateEntity(accountInfo, account);
        }

        repository.save(account);

        outboxRepository.save(OutboxEvent.builder()
                .eventId(UUID.randomUUID())
                .accountId(accountId)
                .time(LocalDateTime.now())
                .action("ACCOUNT_UPDATE")
                .details("New Account Info: " + jsonMapper.writeValueAsString(accountInfo))
                .result("SUCCESS")
                .build());

        return mapper.toDto(account);
    }

    public AccountInfo getAccountInfo(String accountId) {
        var account = repository.getAccountByAccountId(accountId);
        return mapper.toDto(account);
    }

    public List<AccountShortInfo> getAccountList() {
        return repository.findAll().stream()
                .map(mapper::toShortDto)
                .toList();
    }

    @Transactional(isolation = Isolation.SERIALIZABLE,
            rollbackFor = {NoSuchAccountException.class, NotEnoughMoneyException.class,
                    ConflictException.class, UnexpectedBehaviorException.class}
    )
    public CashInfo transfer(TransferRequest request) throws NoSuchAccountException, NotEnoughMoneyException, ConflictException, UnexpectedBehaviorException {

        var type = OperationType.MONEY_TRANSFER;

        if(operationWriter.tryRegister(
                request.operationId(), request.fromAccountId(),
                type, request.amount()
        )
        ) {
            moneyService.transferMoney(request);

            var result = moneyService.getCashInfo(request.fromAccountId());

            operationWriter.complete(request.operationId(), request.fromAccountId(), jsonMapper.writeValueAsString(result));

            return result;
        }

        var operation = operationWriter.getOperationResult(request.operationId(), request.fromAccountId());

        if(operation.isPresent()) {
            var op = operation.get();
            if (!op.type().equals(type)
                    || op.amount().compareTo(request.amount()) != 0) {
                throw new BadOperationException();
            }
            if(op.result().isEmpty()) {
                throw new ConflictException("Operation in progress");
            }
            return op.result().get();
        }
        throw new UnexpectedBehaviorException("Непредвиденное поведение");
    }

    @Transactional(isolation = Isolation.SERIALIZABLE,
            rollbackFor = {NoSuchAccountException.class, NotEnoughMoneyException.class,
                    ConflictException.class, UnexpectedBehaviorException.class}
    )
    public CashInfo cash(CashRequest request) throws NoSuchAccountException, NotEnoughMoneyException, ConflictException, UnexpectedBehaviorException {
        log.info("Performing cash operation");

        var type = cashActionMapper.toOperationType(request.action());

        if(operationWriter.tryRegister(
                request.operationId(), request.accountId(),
                type, request.amount()
        )
        ) {
            switch (request.action()) {
                case GET -> moneyService.getMoney(request.accountId(), request.amount());
                case PUT -> moneyService.putMoney(request.accountId(), request.amount());
            }

            var result = moneyService.getCashInfo(request.accountId());

            operationWriter.complete(request.operationId(), request.accountId(), jsonMapper.writeValueAsString(result));

            return result;
        }

        var operation = operationWriter.getOperationResult(request.operationId(), request.accountId());

        if(operation.isPresent()) {
            var op = operation.get();
            if (!op.type().equals(type)
                    || op.amount().compareTo(request.amount()) != 0) {
                throw new BadOperationException();
            }
            if(op.result().isEmpty()) {
                throw new ConflictException("Operation in progress");
            }
            return op.result().get();
        }
        throw new UnexpectedBehaviorException("Непредвиденное поведение");
    }

}
