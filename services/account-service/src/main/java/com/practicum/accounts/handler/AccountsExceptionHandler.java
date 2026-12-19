package com.practicum.accounts.handler;

import com.practicum.accounts.exception.*;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class AccountsExceptionHandler {

    @ExceptionHandler( NotEnoughMoneyException.class )
    public ResponseEntity<String> handleNotEnoughMoneyException() {
        return ResponseEntity.badRequest().body("На счете недостаточно денег!");
    }

    @ExceptionHandler( NoSuchAccountException.class )
    public ResponseEntity<String> handleNoSuchAccountException() {
        return ResponseEntity.badRequest().body("Аккаунта не существует!");
    }

    @ExceptionHandler( BadOperationException.class )
    public ResponseEntity<String> handleBadOperationException(BadOperationException e) {
        return ResponseEntity.badRequest().body(e.getMessage());
    }

    @ExceptionHandler( ForbiddenException.class )
    public ResponseEntity<String> handleForbiddenException(ForbiddenException e) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body("Запрещенная операция");
    }

    @ExceptionHandler( ConflictException.class )
    public ResponseEntity<String> handleForbiddenException(ConflictException e) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body("Операция уже обрабатывается");
    }

    @ExceptionHandler( UnexpectedBehaviorException.class )
    public ResponseEntity<String> handleForbiddenException(UnexpectedBehaviorException e) {
        return ResponseEntity.internalServerError().body("Ошибка сервера");
    }
}
