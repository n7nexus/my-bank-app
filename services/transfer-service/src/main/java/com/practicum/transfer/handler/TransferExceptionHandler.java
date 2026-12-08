package com.practicum.transfer.handler;

import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.reactive.function.client.WebClientResponseException;

import javax.naming.ServiceUnavailableException;

@RestControllerAdvice
public class TransferExceptionHandler {
    @ExceptionHandler( WebClientResponseException.class )
    public ResponseEntity<String> handleWebClientResponseException(WebClientResponseException e) {
        return ResponseEntity.status(e.getStatusCode()).body(e.getResponseBodyAsString());
    }

    @ExceptionHandler( ServiceUnavailableException.class )
    public ResponseEntity<String> handleServiceUnavailableException(ServiceUnavailableException e) {
        return ResponseEntity.status(HttpStatusCode.valueOf(500)).body(e.getMessage());
    }
}