package com.practicum.webui.client;

import com.practicum.webui.dto.account.AccountInfo;
import com.practicum.webui.dto.account.AccountShortInfo;
import com.practicum.webui.dto.account.AccountUpdateInfo;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import lombok.RequiredArgsConstructor;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;

import java.util.List;

@Service
@RequiredArgsConstructor
public class AccountClient {
    public static final String ACCOUNT_URI = "/account/";
    private final WebClient client;

    @CircuitBreaker(name = "accountClient", fallbackMethod = "accountInfoFallback")
    public AccountInfo getAccountInfo(String accountId) {
        return client.get()
        .uri(ACCOUNT_URI + accountId)
        .retrieve()
        .bodyToMono(AccountInfo.class)
        .block();
    }

    public AccountInfo accountInfoFallback(String accountId, Throwable t) {
        // вернуть безопасное значение типа AccountInfo
        return null; // или null, или объект-заглушку
    }

    @CircuitBreaker(name = "accountClient", fallbackMethod = "accountListFallback")
    public List<AccountShortInfo> getAccountList() {
        return client.get()
                .uri(ACCOUNT_URI)
                .retrieve()
                .bodyToMono(new ParameterizedTypeReference<List<AccountShortInfo>>() {})
                .block();
    }

    public List<AccountShortInfo> accountListFallback(Throwable t) {
        return List.of(); // пустой список как безопасное значение
    }

    @CircuitBreaker(name = "accountClient", fallbackMethod = "createOrUpdateFallback")
    public AccountInfo createOrUpdateAccount(AccountUpdateInfo accountInfo) {
        return client.post()
                .uri(ACCOUNT_URI)
                .bodyValue(accountInfo)
                .retrieve()
                .bodyToMono(AccountInfo.class)
                .block();
    }

    public AccountInfo createOrUpdateFallback(AccountUpdateInfo accountInfo, Throwable t) {
        return null;
    }
}
