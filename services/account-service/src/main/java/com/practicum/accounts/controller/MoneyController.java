package com.practicum.accounts.controller;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.practicum.accounts.dto.cash.CashInfo;
import com.practicum.accounts.dto.cash.CashRequest;
import com.practicum.accounts.dto.transfer.TransferRequest;
import com.practicum.accounts.exception.ConflictException;
import com.practicum.accounts.exception.NoSuchAccountException;
import com.practicum.accounts.exception.NotEnoughMoneyException;
import com.practicum.accounts.exception.UnexpectedBehaviorException;
import com.practicum.accounts.service.AccountService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/money")
@Slf4j
public class MoneyController {

    private final AccountService accountService;

    @PostMapping("/transfer")
    @PreAuthorize("hasRole('SERVICE') && hasAuthority('accounts.write')")
    public CashInfo transferMoney(@RequestBody TransferRequest request, JwtAuthenticationToken authentication) throws NoSuchAccountException, NotEnoughMoneyException, ConflictException, UnexpectedBehaviorException {
        return accountService.transfer(request);
    }

    @PostMapping("/")
    @PreAuthorize("hasRole('SERVICE') && hasAuthority('accounts.write')")
    public CashInfo cash(@RequestBody CashRequest request, JwtAuthenticationToken authentication) throws NoSuchAccountException, NotEnoughMoneyException, ConflictException, UnexpectedBehaviorException {
        return accountService.cash(request);
    }

}
