package com.practicum.accounts.contract;


import com.practicum.accounts.dto.account.AccountInfo;
import com.practicum.accounts.dto.cash.CashAction;
import com.practicum.accounts.dto.cash.CashInfo;
import com.practicum.accounts.exception.ConflictException;
import com.practicum.accounts.exception.NoSuchAccountException;
import com.practicum.accounts.exception.NotEnoughMoneyException;
import com.practicum.accounts.exception.UnexpectedBehaviorException;
import com.practicum.accounts.service.*;
import io.restassured.module.mockmvc.RestAssuredMockMvc;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.liquibase.autoconfigure.LiquibaseAutoConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.mockito.Mockito.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("contract-test")
@ImportAutoConfiguration(exclude = LiquibaseAutoConfiguration.class)
public abstract class BaseAccountContractTest {

    @Autowired
    protected MockMvc mockMvc;

    @MockitoBean
    protected AccountService accountService;

    @MockitoBean
    protected MoneyService moneyService;

    @MockitoBean
    protected OutboxPublisher outboxPublisher;

    @MockitoBean
    protected OperationWriter operationWriter;

    @MockitoBean
    protected OutboxTxService outboxTxService;

    @Autowired
    protected JsonMapper jsonMapper;



    @BeforeEach
    void setup() throws NoSuchAccountException, NotEnoughMoneyException, ConflictException, UnexpectedBehaviorException {
        RestAssuredMockMvc.mockMvc(mockMvc);

        var listOfActiveAccs = List.of("tu1", "tu2");

        when(accountService.getAccountInfo("tu1"))
                .thenReturn(new AccountInfo("tu1", "Денис", LocalDate.of(1999, 11, 12), BigDecimal.valueOf(200)));

        doThrow(NoSuchAccountException.class).when(accountService)
                .transfer(argThat(req ->
                            !listOfActiveAccs.contains(req.fromAccountId()) || !listOfActiveAccs.contains(req.toAccountId())
                        )
                );
        doThrow(NotEnoughMoneyException.class).when(accountService).transfer(
                argThat(req ->
                        listOfActiveAccs.contains(req.fromAccountId())
                                && listOfActiveAccs.contains(req.toAccountId())
                                && BigDecimal.valueOf(400).compareTo(req.amount()) < 0
                )
        );

        doThrow(NoSuchAccountException.class)
                .when(accountService)
                .cash(argThat(arg -> !listOfActiveAccs.contains(arg)
                        && CashAction.GET.equals(arg.action()))
                );
        doThrow(NoSuchAccountException.class)
                .when(accountService)
                .cash(argThat(arg -> !listOfActiveAccs.contains(arg)
                        && CashAction.PUT.equals(arg.action()))
                );

        doThrow(NotEnoughMoneyException.class)
                .when(accountService)
                .cash(argThat(arg -> listOfActiveAccs.contains(arg)
                        && CashAction.GET.equals(arg.action())
                        && arg.amount().compareTo(BigDecimal.valueOf(400))>0)
                );

        doReturn(new CashInfo("Денис", BigDecimal.valueOf(200))).when(accountService)
                .cash(argThat(arg -> arg.accountId().equals("tu1")
                        && CashAction.GET.equals(arg.action())
                        && BigDecimal.valueOf(200).compareTo(arg.amount()) == 0
                ));
        doReturn(new CashInfo("Денис", BigDecimal.valueOf(400))).when(accountService)
                .cash(argThat(arg -> arg.accountId().equals("tu1")
                        && CashAction.PUT.equals(arg.action())
                        && BigDecimal.valueOf(200).compareTo(arg.amount()) == 0
                ));
        doReturn(new CashInfo("Денис", BigDecimal.valueOf(400))).when(accountService)
                .transfer(argThat(arg -> arg.fromAccountId().equals("tu1")
                        && arg.toAccountId().equals("tu2")
                        && BigDecimal.valueOf(200).compareTo(arg.amount()) == 0
                ));
    }
}

