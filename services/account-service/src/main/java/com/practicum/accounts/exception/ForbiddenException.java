package com.practicum.accounts.exception;

import lombok.NoArgsConstructor;

@NoArgsConstructor
public class ForbiddenException extends Exception {
    public ForbiddenException(String message) {
        super(message);
    }

}
