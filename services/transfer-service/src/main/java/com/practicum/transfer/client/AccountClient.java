package com.practicum.transfer.client;

import com.practicum.transfer.dto.CashInfo;
import com.practicum.transfer.dto.TransferRequest;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;

@Service
@RequiredArgsConstructor
@Slf4j
public class AccountClient {
    public static final String ACCOUNT_MONEY_URI = "/money/";
    private final WebClient client;

    @Retry(name = "accountClient")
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
        if (throwable instanceof io.github.resilience4j.circuitbreaker.CallNotPermittedException) {
            log.error("Fallback вызван, потому что Circuit Breaker разомкнут (OPEN). Запрос не был отправлен.", throwable);
        } else {
            // В противном случае это реальная ошибка вызова
            log.error("Fallback вызван из-за ошибки при вызове Account Service. Тип ошибки: {}", throwable.getClass().getName(), throwable);
            if (throwable instanceof WebClientResponseException.BadRequest badRequest) {
                throw badRequest; // пробрасываем дальше
            }
            if (throwable instanceof WebClientResponseException.Forbidden forbiddenRequest) {
                throw forbiddenRequest; // пробрасываем дальше
            }
        }
        return null;
    }
}
