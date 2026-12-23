package com.auto_payments.exception;

import com.auto_payments.dto.rs.ErrorResponse;
import jakarta.persistence.OptimisticLockException;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.transaction.TransactionSystemException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.net.URI;

@RestControllerAdvice
@Slf4j
public class GlobalExceptionHandler {

    @ExceptionHandler(Exception.class)
    public ErrorResponse handleException(Exception e, HttpServletRequest request) {
        log.error("Ошибка: ", e);
        return new ErrorResponse(
                URI.create("about:blank").toString(),
                HttpStatus.INTERNAL_SERVER_ERROR.toString(),
                HttpStatus.INTERNAL_SERVER_ERROR.value(),
                e.getMessage(),
                request.getRequestURI()
        );
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    @ResponseStatus(HttpStatus.UNPROCESSABLE_CONTENT)
    public ProblemDetail handleValidationException(MethodArgumentNotValidException e, HttpServletRequest request) {
        log.error("Ошибка: ", e);
        ProblemDetail problemDetail = ProblemDetail.forStatusAndDetail(HttpStatus.UNPROCESSABLE_CONTENT, e.getMessage());
        problemDetail.setTitle("Ошибка валидации");
        problemDetail.setType(URI.create("about:blank"));
        problemDetail.setInstance(URI.create(request.getRequestURI()));
        problemDetail.setProperty("errors", e.getBindingResult().getFieldErrors().stream()
                .map(ex -> java.util.Map.of(
                        "field", ex.getField(),
                        "message", ex.getDefaultMessage()))
                .toList());
        return problemDetail;
    }


    @ExceptionHandler(ResourceNotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public ErrorResponse handleResourceNotFoundException(ResourceNotFoundException e, HttpServletRequest request) {
        log.error("Ошибка: ", e);
        return new ErrorResponse(
                URI.create("about:blank").toString(),
                HttpStatus.NOT_FOUND.toString(),
                HttpStatus.NOT_FOUND.value(),
                e.getMessage(),
                request.getRequestURI());
    }

    @ExceptionHandler(InvalidStatusTransitionException.class)
    @ResponseStatus(HttpStatus.UNPROCESSABLE_CONTENT)
    public ErrorResponse handleIllegalState(InvalidStatusTransitionException e, HttpServletRequest request) {
        return new ErrorResponse(
                URI.create("about:blank").toString(),
                HttpStatus.UNPROCESSABLE_CONTENT.toString(),
                HttpStatus.UNPROCESSABLE_CONTENT.value(),
                e.getMessage(),
                request.getRequestURI()
        );
    }

    @ExceptionHandler(OptimisticLockException.class)
    public ErrorResponse handleOptimisticLockException(OptimisticLockException e, HttpServletRequest request) {
        log.error("Ошибка: ", e);
        return new ErrorResponse(
                URI.create("about:blank").toString(),
                HttpStatus.CONFLICT.toString(),
                HttpStatus.CONFLICT.value(),
                e.getMessage(),
                request.getRequestURI()
        );
    }

    @ExceptionHandler(ConflictException.class)
    @ResponseStatus(HttpStatus.UNPROCESSABLE_CONTENT)
    public ErrorResponse handleConflictException(ConflictException e, HttpServletRequest request) {
        log.error("Ошибка: ", e);
        return new ErrorResponse(
                URI.create("about:blank").toString(),
                HttpStatus.UNPROCESSABLE_CONTENT.toString(),
                HttpStatus.UNPROCESSABLE_CONTENT.value(),
                e.getMessage(),
                request.getRequestURI()
        );
    }

}
