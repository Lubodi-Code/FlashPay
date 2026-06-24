package com.flashpay.infrastructure.web;

import com.flashpay.application.ConcurrentTransferException;
import com.flashpay.domain.exception.AccountNotFoundException;
import com.flashpay.domain.exception.CurrencyMismatchException;
import com.flashpay.domain.exception.InsufficientFundsException;
import com.flashpay.domain.exception.SameAccountTransferException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.stream.Collectors;

/** Maps domain/application errors to clean HTTP problem responses (RFC 7807). */
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(InsufficientFundsException.class)
    public ProblemDetail insufficientFunds(InsufficientFundsException ex) {
        return problem(HttpStatus.UNPROCESSABLE_ENTITY, "Insufficient funds", ex.getMessage());
    }

    @ExceptionHandler(AccountNotFoundException.class)
    public ProblemDetail accountNotFound(AccountNotFoundException ex) {
        return problem(HttpStatus.NOT_FOUND, "Account not found", ex.getMessage());
    }

    @ExceptionHandler({SameAccountTransferException.class, CurrencyMismatchException.class})
    public ProblemDetail badTransfer(RuntimeException ex) {
        return problem(HttpStatus.BAD_REQUEST, "Invalid transfer", ex.getMessage());
    }

    @ExceptionHandler(ConcurrentTransferException.class)
    public ProblemDetail concurrency(ConcurrentTransferException ex) {
        return problem(HttpStatus.CONFLICT, "Concurrent modification", ex.getMessage());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ProblemDetail validation(MethodArgumentNotValidException ex) {
        String detail = ex.getBindingResult().getFieldErrors().stream()
                .map(e -> e.getField() + ": " + e.getDefaultMessage())
                .collect(Collectors.joining("; "));
        return problem(HttpStatus.BAD_REQUEST, "Validation failed", detail);
    }

    private ProblemDetail problem(HttpStatus status, String title, String detail) {
        ProblemDetail pd = ProblemDetail.forStatus(status);
        pd.setTitle(title);
        pd.setDetail(detail);
        return pd;
    }
}
