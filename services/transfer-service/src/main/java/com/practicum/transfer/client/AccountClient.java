package com.practicum.transfer.client;

import com.practicum.transfer.dto.CashInfo;
import com.practicum.transfer.dto.TransferRequest;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;

@Service
@RequiredArgsConstructor
public class AccountClient {
    public static final String ACCOUNT_MONEY_URI = "/money/";
    private final WebClient client;

    @CircuitBreaker(
            name = "accountClient",
            fallbackMethod = "transferFallback"
    )
    public CashInfo transfer(TransferRequest transferRequest) {
        return client.post()
                .uri(ACCOUNT_MONEY_URI + "transfer")
                .bodyValue(transferRequest)
                .retrieve()
                .bodyToMono(CashInfo.class)
                .block();
    }

    public CashInfo transferFallback(TransferRequest transferRequest, Throwable throwable) {
        if (throwable instanceof WebClientResponseException.BadRequest badRequest) {
            throw badRequest; // пробрасываем дальше
        }
        return null;
    }
}
