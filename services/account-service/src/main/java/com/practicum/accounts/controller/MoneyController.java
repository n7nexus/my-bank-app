package com.practicum.accounts.controller;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.practicum.accounts.dto.cash.CashInfo;
import com.practicum.accounts.dto.cash.CashRequest;
import com.practicum.accounts.dto.transfer.TransferRequest;
import com.practicum.accounts.exception.BadOperationException;
import com.practicum.accounts.exception.NoSuchAccountException;
import com.practicum.accounts.exception.NotEnoughMoneyException;
import com.practicum.accounts.mapper.CashActionMapper;
import com.practicum.accounts.model.OperationType;
import com.practicum.accounts.service.MoneyService;
import com.practicum.accounts.service.OperationWriter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import tools.jackson.databind.json.JsonMapper;

@RestController
@RequiredArgsConstructor
@RequestMapping("/money")
@Slf4j
public class MoneyController {

    private final MoneyService moneyService;
    private final OperationWriter operationWriter;
    private final CashActionMapper cashActionMapper;
    private final JsonMapper jsonMapper;

    @PostMapping("/transfer")
    @PreAuthorize("hasRole('SERVICE') && hasAuthority('accounts.write')")
    public CashInfo transferMoney(@RequestBody TransferRequest transferRequest, JwtAuthenticationToken authentication) throws NoSuchAccountException, NotEnoughMoneyException {
        var operation = operationWriter.getOperationResult(transferRequest.operationId(), transferRequest.fromAccountId());
        if(operation.isEmpty()) {
            moneyService.transferMoney(transferRequest);
            var result = moneyService.getCashInfo(transferRequest.fromAccountId());

            operationWriter.writeOperation(
                    transferRequest.operationId(),
                    transferRequest.fromAccountId(),
                    OperationType.MONEY_TRANSFER,
                    jsonMapper.writeValueAsString(result),
                    transferRequest.hashCode()
            );

            return result;
        } else {
            if(!operation.get().requestHash().equals(transferRequest.hashCode())) {
                throw new BadOperationException();
            }
            return operation.get().result();
        }
    }

    @PostMapping("/")
    @PreAuthorize("hasRole('SERVICE') && hasAuthority('accounts.write')")
    public CashInfo cash(@RequestBody CashRequest request, JwtAuthenticationToken authentication) throws NoSuchAccountException, NotEnoughMoneyException, JsonProcessingException {
        log.info("Performing cash operation");
        var operation = operationWriter.getOperationResult(request.operationId(), request.accountId());
        if(operation.isEmpty()) {
            switch (request.action()) {
                case GET -> moneyService.getMoney(request.accountId(), request.amount());
                case PUT -> moneyService.putMoney(request.accountId(), request.amount());
            }

            var result = moneyService.getCashInfo(request.accountId());


            operationWriter.writeOperation(
                    request.operationId(),
                    request.accountId(),
                    cashActionMapper.toOperationType(request.action()),
                    jsonMapper.writeValueAsString(result),
                    request.hashCode()
            );
            return result;
        } else {
            if(!operation.get().requestHash().equals(request.hashCode())) {
                throw new BadOperationException();
            }
            return operation.get().result();
        }
    }

}
