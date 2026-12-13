package com.practicum.accounts.controller;

import com.practicum.accounts.dto.account.AccountInfo;
import com.practicum.accounts.dto.account.AccountShortInfo;
import com.practicum.accounts.dto.account.AccountUpdateInfo;
import com.practicum.accounts.exception.ForbiddenException;
import com.practicum.accounts.service.AccountService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
@Slf4j
public class AccountController {

    public static final String PREFERRED_USERNAME = "preferred_username";
    private final AccountService accountService;

    @PostMapping("/")
    @PreAuthorize("hasRole('USER')")
    public AccountInfo createOrUpdateAccount(@RequestBody AccountUpdateInfo accountInfo, JwtAuthenticationToken authentication) {
        return accountService.createOrUpdateAccount(authentication.getToken().getClaimAsString(PREFERRED_USERNAME), accountInfo);
    }

    @GetMapping("/{accountId}")
    @PreAuthorize("hasRole('USER')")
    public AccountInfo getAccountInfo(@PathVariable("accountId") String accountId, JwtAuthenticationToken authentication) throws ForbiddenException {
        log.info(authentication.getToken().getClaimAsString(PREFERRED_USERNAME));
        if(accountId.equals(authentication.getToken().getClaimAsString(PREFERRED_USERNAME))) {
            log.info("Performing cash operation");
            return accountService.getAccountInfo(accountId);
        }
        throw new ForbiddenException();
    }

    @GetMapping("/")
    @PreAuthorize("hasRole('USER')")
    public List<AccountShortInfo> getAccountList() {
        log.info("Trying to get list of accounts");
        return accountService.getAccountList();
    }
}
