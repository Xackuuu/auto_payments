package com.auto_payments.exception;

import com.auto_payments.dto.rs.ErrorResponse;
import jakarta.persistence.OptimisticLockException;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.transaction.TransactionSystemException;
import org.springframework.web.HttpMediaTypeNotAcceptableException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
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

    @ExceptionHandler(HttpMessageNotReadableException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ErrorResponse handleHttpMessageNotReadableException(HttpMessageNotReadableException e, HttpServletRequest request) {
        log.error("Ошибка: ", e);
        return new ErrorResponse(
                URI.create("about:blank").toString(),
                HttpStatus.BAD_REQUEST.toString(),
                HttpStatus.BAD_REQUEST.value(),
                e.getMessage(),
                request.getRequestURI());
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    @ResponseStatus(HttpStatus.METHOD_NOT_ALLOWED)
    public ErrorResponse handleHttpRequestMethodNotSupportedException(HttpRequestMethodNotSupportedException e, HttpServletRequest request) {
        log.error("Ошибка: ", e);
        return new ErrorResponse(
                URI.create("about:blank").toString(),
                HttpStatus.METHOD_NOT_ALLOWED.toString(),
                HttpStatus.METHOD_NOT_ALLOWED.value(),
                e.getMessage(),
                request.getRequestURI());
    }

    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    @ResponseStatus(HttpStatus.UNSUPPORTED_MEDIA_TYPE)
    public ErrorResponse handleHttpMediaTypeNotSupportedException(HttpMediaTypeNotSupportedException e, HttpServletRequest request) {
        log.error("Ошибка: ", e);
        return new ErrorResponse(
                URI.create("about:blank").toString(),
                HttpStatus.UNSUPPORTED_MEDIA_TYPE.toString(),
                HttpStatus.UNSUPPORTED_MEDIA_TYPE.value(),
                e.getMessage(),
                request.getRequestURI());
    }

    @ExceptionHandler(HttpMediaTypeNotAcceptableException.class)
    @ResponseStatus(HttpStatus.NOT_ACCEPTABLE)
    public ErrorResponse handleHttpMediaTypeNotAcceptableException(HttpMediaTypeNotAcceptableException e, HttpServletRequest request) {
        log.error("Ошибка: ", e);
        return new ErrorResponse(
                URI.create("about:blank").toString(),
                HttpStatus.NOT_ACCEPTABLE.toString(),
                HttpStatus.NOT_ACCEPTABLE.value(),
                e.getMessage(),
                request.getRequestURI());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    @ResponseStatus(HttpStatus.UNPROCESSABLE_CONTENT)
    public ProblemDetail handleMethodArgumentNotValidException(MethodArgumentNotValidException e, HttpServletRequest request) {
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
