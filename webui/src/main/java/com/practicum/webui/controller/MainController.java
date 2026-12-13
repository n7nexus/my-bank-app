package com.practicum.webui.controller;

import com.practicum.webui.client.AccountClient;
import com.practicum.webui.client.CashClient;
import com.practicum.webui.client.TransferClient;
import com.practicum.webui.dto.account.AccountInfo;
import com.practicum.webui.dto.account.AccountUpdateInfo;
import com.practicum.webui.dto.cash.CashAction;
import com.practicum.webui.dto.cash.CashRequest;
import com.practicum.webui.dto.transfer.TransferRequest;
import com.practicum.webui.service.AccountSessionStorageService;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.NonNull;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;


/**
 * Контроллер main.html.
 *
 * Используемая модель для main.html:
 *      model.addAttribute("name", name);
 *      model.addAttribute("birthdate", birthdate.format(DateTimeFormatter.ISO_DATE));
 *      model.addAttribute("sum", sum);
 *      model.addAttribute("accounts", accounts);
 *      model.addAttribute("errors", errors);
 *      model.addAttribute("info", info);
 *
 * Поля модели:
 *      name - Фамилия Имя текущего пользователя, String (обязательное)
 *      birthdate - дата рождения текущего пользователя, String в формате 'YYYY-MM-DD' (обязательное)
 *      sum - сумма на счету текущего пользователя, Integer (обязательное)
 *      accounts - список аккаунтов, которым можно перевести деньги, List<AccountDto> (обязательное)
 *      errors - список ошибок после выполнения действий, List<String> (не обязательное)
 *      info - строка успешности после выполнения действия, String (не обязательное)
 *
 * С примерами использования можно ознакомиться в тестовом классе заглушке AccountStub
 */

@Controller
@RequiredArgsConstructor
public class MainController {

    public static final String REDIRECT_ACCOUNT = "redirect:/account";
    public static final String ERRORS_ATTRIBUTE = "errors";
    public static final String INFO_ATTRIBUTE = "info";
    private final AccountClient accountClient;
    private final CashClient cashClient;
    private final TransferClient transferClient;

    private final AccountSessionStorageService accountSessionStorageService;

    /**
     * GET /.
     * Редирект на GET /account
     */
    @GetMapping
    public String index() {
        return REDIRECT_ACCOUNT;
    }

    /**
     * GET /account.
     * Что нужно сделать:
     * 1. Сходить в сервис accounts через Gateway API для получения данных аккаунта по REST
     * 2. Заполнить модель main.html полученными из ответа данными
     * 3. Текущего пользователя можно получить из контекста Security
     */
    @GetMapping("/account")
    public String getAccount(Model model, @AuthenticationPrincipal OidcUser oidcUser) {
        List<String> errors = new ArrayList<>();
        var redirectedErrors = (List<String>) model.getAttribute(ERRORS_ATTRIBUTE);
        if (redirectedErrors != null) {
            errors.addAll(redirectedErrors);
        }
        AccountInfo accountInfo = null;
        try {
            accountInfo = accountClient.getAccountInfo(oidcUser.getPreferredUsername());
        } catch (WebClientResponseException e) {
            errors.add(formatWebClientExceptionMessage(e));
        }
        if(accountInfo != null) {
            accountSessionStorageService.storeUserData(accountInfo);
        } else {
            accountSessionStorageService.resetUserData();
            errors.add("Данные пользователя не заданы");
        }

        var accountsList = accountClient.getAccountList();
        accountSessionStorageService.storeAccountList(accountsList);

        accountSessionStorageService.fillModel(model, errors);
        return "main";
    }

    private static @NonNull String formatWebClientExceptionMessage(WebClientResponseException e) {
        return "Code: " + e.getStatusCode() + " Message: " + e.getResponseBodyAsString();
    }

    /**
     * POST /account.
     * Что нужно сделать:
     * 1. Сходить в сервис accounts через Gateway API для изменения данных текущего пользователя по REST
     * 2. Заполнить модель main.html полученными из ответа данными
     * 3. Текущего пользователя можно получить из контекста Security
     *
     * Изменяемые данные:
     * 1. name - Фамилия Имя
     * 2. birthdate - дата рождения в формате YYYY-DD-MM
     */
    @PostMapping("/account")
    public String editAccount(
            Model model,
            @RequestParam("name") String name,
            @RequestParam("birthdate") LocalDate birthdate,
            RedirectAttributes redirectAttributes
    ) {
        List<String> errors = new ArrayList<>();
        if(birthdate.plusYears(18).isAfter(LocalDate.now())) {
            errors.add("Возраст меньше 18 лет!!!");
        }

        if(name.isBlank()) {
            errors.add("Имя не заполнено!");
        }

        if(errors.isEmpty()) {
            var accountInfo = accountClient.createOrUpdateAccount(new AccountUpdateInfo(name, birthdate));
            if (accountInfo == null) {
                errors.add("Что-то пошло не так, сервис временно недоступен!");
            } else {
                redirectAttributes.addFlashAttribute(INFO_ATTRIBUTE, "Данные успешно обновлены");
            }
        }
        redirectAttributes.addFlashAttribute(ERRORS_ATTRIBUTE, errors);


        return REDIRECT_ACCOUNT;
    }

    /**
     * POST /cash.
     * Что нужно сделать:
     * 1. Сходить в сервис cash через Gateway API для снятия/пополнения счета текущего аккаунта по REST
     * 2. Заполнить модель main.html полученными из ответа данными
     * 3. Текущего пользователя можно получить из контекста Security
     *
     * Параметры:
     * 1. value - сумма списания
     * 2. action - GET (снять), PUT (пополнить)
     */
    @PostMapping("/cash")
    public String editCash(
            @RequestParam("value") BigDecimal value,
            @RequestParam("action") CashAction action,
            @AuthenticationPrincipal OidcUser oidcUser,
            RedirectAttributes redirectAttributes) {

        String operationId = UUID.randomUUID().toString();
        List<String> errs = new ArrayList<>();
        try {
            var response = cashClient.editCash(new CashRequest(operationId, oidcUser.getPreferredUsername(), value, action));
            if (response == null) {
                errs.add("Что-то пошло не так, сервис временно недоступен!");
            }
        } catch (WebClientResponseException e) {
            errs.add(formatWebClientExceptionMessage(e));
        }

        redirectAttributes.addFlashAttribute(ERRORS_ATTRIBUTE, errs);
        if(!errs.isEmpty()) {
            redirectAttributes.addFlashAttribute(INFO_ATTRIBUTE, "Операция выполнена успешно");
        }

        return REDIRECT_ACCOUNT;
    }

    /**
     * POST /transfer.
     * Что нужно сделать:
     * 1. Сходить в сервис accounts через Gateway API для перевода со счета текущего аккаунта на счет другого аккаунта по REST
     * 2. Заполнить модель main.html полученными из ответа данными
     * 3. Текущего пользователя можно получить из контекста Security
     *
     * Параметры:
     * 1. value - сумма списания
     * 2. login - логин пользователя получателя
     */
    @PostMapping("/transfer")
    public String transfer(
            @RequestParam("value") BigDecimal value,
            @RequestParam("login") String login,
            @AuthenticationPrincipal OidcUser oidcUser,
            RedirectAttributes redirectAttributes
    ) {

        List<String> errors = new ArrayList<>();
        String operationId = UUID.randomUUID().toString();
        try {
            var response = transferClient.transfer(new TransferRequest(operationId, oidcUser.getPreferredUsername(), login, value));
            if (response == null) {
                errors.add("Что-то пошло не так, сервис временно недоступен!");
            }
        } catch (WebClientResponseException e) {
            errors.add(formatWebClientExceptionMessage(e));
        }

        redirectAttributes.addFlashAttribute(ERRORS_ATTRIBUTE, errors);
        if(!errors.isEmpty()) {
            redirectAttributes.addFlashAttribute(INFO_ATTRIBUTE, "Перевод выполнен успешно");
        }

        return REDIRECT_ACCOUNT;
    }
}
