package com.practicum.cash.controller;

import com.practicum.cash.client.AccountClient;
import com.practicum.cash.dto.CashInfo;
import com.practicum.cash.dto.CashRequest;
import com.practicum.cash.exception.ForbiddenException;
import com.practicum.cash.service.CashService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import javax.naming.ServiceUnavailableException;

@RestController
@RequiredArgsConstructor
@Slf4j
public class CashController {

    private final AccountClient accountClient;
    private final CashService service;

    @PostMapping("/")
    @PreAuthorize("hasRole('USER') && hasAuthority('cash.ops')")
    public CashInfo editCash(@Valid @RequestBody CashRequest request, JwtAuthenticationToken authentication) throws ServiceUnavailableException {
        if(request.accountId().equals(authentication.getToken().getClaimAsString("preferred_username"))) {
            log.info("Performing cash operation");
            return service.cashEdit(request);
        }
        throw new ForbiddenException();
    }

}
