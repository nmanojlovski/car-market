package com.manojlovski.carmarket.config.exception;

import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.io.IOException;

@RestControllerAdvice
public class TooManyRequestsHandler {

    // The same 429 and message as every other error, plus the Retry-After header
    @ExceptionHandler(TooManyRequestsException.class)
    public void handle(TooManyRequestsException exception, HttpServletResponse response) throws IOException {
        exception.send(response);
    }
}
