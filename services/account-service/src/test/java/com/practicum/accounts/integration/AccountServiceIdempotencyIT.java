package com.practicum.accounts.integration;

import com.practicum.accounts.client.NotificationClient;
import com.practicum.accounts.dto.account.AccountUpdateInfo;
import com.practicum.accounts.dto.cash.CashAction;
import com.practicum.accounts.dto.cash.CashRequest;
import com.practicum.accounts.dto.transfer.TransferRequest;
import com.practicum.accounts.exception.ConflictException;
import com.practicum.accounts.exception.NoSuchAccountException;
import com.practicum.accounts.exception.NotEnoughMoneyException;
import com.practicum.accounts.exception.UnexpectedBehaviorException;
import com.practicum.accounts.model.Operation;
import com.practicum.accounts.repository.AccountRepository;
import com.practicum.accounts.repository.OperationRepository;
import com.practicum.accounts.service.AccountService;
import com.practicum.accounts.service.MoneyService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

@Testcontainers
@SpringBootTest(properties = {
        "logging.level.org.hibernate.SQL=DEBUG",
        "logging.level.org.hibernate.orm.jdbc.bind=TRACE",
        "spring.jpa.properties.hibernate.format_sql=true"
})
class AccountServiceIdempotencyIT {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:18-alpine")
            .withDatabaseName("bank")
            .withUsername("bank")
            .withPassword("bank")
            .withInitScript("init.sql");

    @Autowired
    AccountService accountService;
    @Autowired
    AccountRepository accountRepository;
    @Autowired
    MoneyService moneyService;
    @Autowired
    OperationRepository operationRepository;
    @MockitoBean
    NotificationClient notificationClient;

    private static final String ACC_A = "acc-a";
    private static final String ACC_B = "acc-b";

    @BeforeEach
    void setUp() throws NoSuchAccountException {
        operationRepository.deleteAll();
        accountRepository.deleteAll();
        var now = LocalDate.now();
        accountService.createOrUpdateAccount(ACC_A, new AccountUpdateInfo("Alice", now.minusYears(20)));
        accountService.createOrUpdateAccount(ACC_B, new AccountUpdateInfo("Bob", now.minusYears(22)));
        moneyService.putMoney(ACC_A, BigDecimal.valueOf(1000));
        moneyService.putMoney(ACC_B, BigDecimal.valueOf(1000));

    }

    // ============================================================
    // ТЕСТ 1. Два одновременных запроса transfer с одним operationId
    // ============================================================
    @Test
    void transfer_twoConcurrentRequestsWithSameOperationId_balanceChangedOnce() throws Exception {
        // given
        var operationId = UUID.randomUUID().toString();
        var request = new TransferRequest(operationId, ACC_A, ACC_B, new BigDecimal(100));

        var executor = Executors.newFixedThreadPool(2);
        var startLatch = new CountDownLatch(1);
        var doneLatch = new CountDownLatch(2);

        Callable<Object> task = () -> {
            startLatch.await();          // стартуем одновременно
            try {
                return accountService.transfer(request);
            } catch (Exception e) {
                return e;                // один из потоков может получить ConflictException("Operation in progress")
            } finally {
                doneLatch.countDown();
            }
        };

        var future1 = executor.submit(task);
        var future2 = executor.submit(task);

        startLatch.countDown();          // одновременный старт
        boolean finished = doneLatch.await(10, TimeUnit.SECONDS);
        assertThat(finished)
                .as("Оба потока должны завершиться за 10 секунд")
                .isTrue();

        executor.shutdownNow();

        // then — баланс изменился РОВНО один раз
        var a = accountRepository.getAccountByAccountId(ACC_A);
        var b = accountRepository.getAccountByAccountId(ACC_B);
        assertThat(a.getMoney()).isEqualByComparingTo(BigDecimal.valueOf(900));
        assertThat(b.getMoney()).isEqualByComparingTo(BigDecimal.valueOf(1100));

        List<Operation> operations = operationRepository.findAll();
        long transferEvents = operations.stream()
                .filter(e -> e.getId() != null && e.getId().getUuid().equals(operationId))
                .count();
        // Важно: outbox пишет AccountService при createOrUpdateAccount (ACCOUNT_UPDATE),
        // а операция transfer регистрируется через operationWriter.
        // Если operationWriter тоже пишет в outbox — проверяем по operationId/accountId.
        assertThat(transferEvents)
                .as("Должна быть ровно одна outbox-запись на успешную transfer-операцию")
                .isEqualTo(1);

        // sanity: один из потоков завершился успешно, второй — либо успешно (idempotent replay), либо ConflictException
        var r1 = future1.get();
        var r2 = future2.get();
        long successCount = java.util.stream.Stream.of(r1, r2)
                .filter(o -> !(o instanceof Throwable))
                .count();
        assertThat(successCount).isGreaterThanOrEqualTo(1);
    }

    // ============================================================
    // ТЕСТ 2. Повтор cash-запроса после "потери ответа" Accounts
    // ============================================================
    @Test
    void cash_repeatAfterLostResponse_balanceChangedOnce() throws NoSuchAccountException, NotEnoughMoneyException, ConflictException, UnexpectedBehaviorException, InterruptedException {
        // given
        var operationId = UUID.randomUUID().toString();
        var put = new CashRequest(operationId, ACC_A, new BigDecimal(200), CashAction.PUT);

        // первый вызов — клиент "потерял ответ", но сервер выполнил операцию
        var firstResult = accountService.cash(put);

        // имитация "потери ответа": клиент повторяет тот же запрос с тем же operationId
        var secondResult = accountService.cash(put);

        // then — баланс изменился ровно один раз (+200, а не +400)
        var a = accountRepository.getAccountByAccountId(ACC_A);
        assertThat(a.getMoney()).isEqualByComparingTo(BigDecimal.valueOf(1200));

        // оба ответа — идентичны (idempotent replay возвращает сохранённый результат)
        assertThat(secondResult).isEqualTo(firstResult);

        // в outbox ровно одна запись по этой операции
        List<Operation> operations = operationRepository.findAll();
        long cashEvents = operations.stream()
                .filter(e -> e.getId() != null && e.getId().getUuid().equals(operationId))
                .count();
        assertThat(cashEvents)
                .as("Должна быть ровно одна outbox-запись на успешную cash-операцию")
                .isEqualTo(1);
    }
}