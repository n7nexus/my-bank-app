package com.practicum.cash;

import com.practicum.cash.client.AccountClient;
import com.practicum.cash.dto.CashRequest;
import com.practicum.cash.model.CashAction;
import com.practicum.cash.service.CashService;
import com.practicum.cash.service.OutboxPublisher;
import com.practicum.cash.service.OutboxTxService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.liquibase.autoconfigure.LiquibaseAutoConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cloud.contract.stubrunner.spring.AutoConfigureStubRunner;
import org.springframework.cloud.contract.stubrunner.spring.StubRunnerProperties;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.web.reactive.function.client.WebClientResponseException;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("contract-test")
@AutoConfigureStubRunner(
        ids = "com.practicum:account-service:+:stubs:8085",
        stubsMode = StubRunnerProperties.StubsMode.LOCAL
)

@ImportAutoConfiguration(exclude = LiquibaseAutoConfiguration.class)
@Import(TestOAuth2Config.class)
public class AccountClientContractTest {

    @Autowired
    private AccountClient accountsClient;

    @MockitoBean
    private CashService cashService;

    @MockitoBean
    private OutboxPublisher outboxPublisher;

    @MockitoBean
    private OutboxTxService outboxTxService;

    @Test
    void shoudPutCashSuccessfully() {
        var result = accountsClient.cashEdit(new CashRequest("1", "tu1", BigDecimal.valueOf(200), CashAction.PUT));


        assertEquals("Денис", result.fullName());
        assertEquals(BigDecimal.valueOf(400), result.amount());
    }

    @Test
    void shoudPutCashUnsuccessfully() {
        var exception = assertThrows(WebClientResponseException.class, () -> accountsClient.cashEdit(new CashRequest("2","tu3", BigDecimal.valueOf(200), CashAction.PUT)));
        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
    }

    @Test
    void shoudGetCashSuccessfully() {
        var result = accountsClient.cashEdit(new CashRequest("3","tu1", BigDecimal.valueOf(200), CashAction.GET));

        assertEquals("Денис", result.fullName());
        assertEquals(BigDecimal.valueOf(200), result.amount());
    }

    @Test
    void shoudGetCashUnsuccessfullyNoSuchAccount() {
        var exception = assertThrows(WebClientResponseException.class, () -> accountsClient.cashEdit(new CashRequest("4","tu3", BigDecimal.valueOf(200), CashAction.GET)));
        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
    }

    @Test
    void shoudGetCashUnsuccessfullyNotEnoughMoney() {
        var exception = assertThrows(WebClientResponseException.class, () -> accountsClient.cashEdit(new CashRequest("5","tu1", BigDecimal.valueOf(500), CashAction.GET)));
        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
    }
}
