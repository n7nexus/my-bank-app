package com.practicum.accounts.exception;

public class BadOperationException extends RuntimeException {
    public BadOperationException(String message) {
        super(message);
    }

    public BadOperationException() {
        super("Операция некорректна!");
    }
}
