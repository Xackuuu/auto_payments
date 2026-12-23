# Ошибки этапа 04 — Spring MVC

## 1. Отсутствует AutoPaymentPeriodValidator (Custom Validator)

**Файл:** `src/main/java/com/auto_payments/validation/AutoPaymentPeriodValidator.java` — **не существует**

**Проблема:** Спецификация Section 5.2 требует custom validator:
```
IF period == CUSTOM THEN customIntervalSeconds MUST NOT BE NULL AND > 0
```

**Требуется создать:**
- `@ValidAutoPaymentPeriod` — аннотация-констрейнт (`@Target({ElementType.TYPE})`, `@Retention(RetentionPolicy.RUNTIME)`)
- `AutoPaymentPeriodValidator` — `ConstraintValidator<ValidAutoPaymentPeriod, AutoPaymentCreateRequest>`

---

## 2. GlobalExceptionHandler — не все обработчики по спецификации

**Файл:** `src/main/java/com/auto_payments/exception/GlobalExceptionHandler.java`

**Проблема:** Спецификация Section 6.1 требует 9 обработчиков, реализовано 4.

| Исключение | HTTP Status | Статус |
|------------|-------------|--------|
| MethodArgumentNotValidException | 422 | ✅ |
| HttpMessageNotReadableException | 400 | ❌ |
| HttpRequestMethodNotSupportedException | 405 | ❌ |
| HttpMediaTypeNotSupportedException | 415 | ❌ |
| HttpMediaTypeNotAcceptableException | 406 | ❌ |
| ResourceNotFoundException | 404 | ✅ |
| ConflictException | 409 | ✅ |
| InvalidStatusTransitionException | 422 | ✅ |
| Exception | 500 | ✅ |

**Требуется добавить 4 обработчика:**
```java
@ExceptionHandler(HttpMessageNotReadableException.class)
public ErrorResponse handleMessageNotReadable(HttpMessageNotReadableException e, HttpServletRequest request) { ... }

@ExceptionHandler(HttpRequestMethodNotSupportedException.class)
public ErrorResponse handleMethodNotSupported(HttpRequestMethodNotSupportedException e, HttpServletRequest request) { ... }

@ExceptionHandler(HttpMediaTypeNotSupportedException.class)
public ErrorResponse handleMediaTypeNotSupported(HttpMediaTypeNotSupportedException e, HttpServletRequest request) { ... }

@ExceptionHandler(HttpMediaTypeNotAcceptableException.class)
public ErrorResponse handleMediaTypeNotAcceptable(HttpMediaTypeNotAcceptableException e, HttpServletRequest request) { ... }
```

---

## 3. LoggingInterceptor — отсутствует postHandle

**Файл:** `src/main/java/com/auto_payments/config/LoggingInterceptor.java`

**Проблема:** Спецификация Section 9.2 требует 3 метода interceptor:
- ✅ preHandle — реализован
- ❌ postHandle — НЕ реализован
- ✅ afterCompletion — реализован

**Требуется добавить:**
```java
@Override
public void postHandle(HttpServletRequest request, HttpServletResponse response, Object handler, @Nullable Exception ex) throws Exception {
    log.info("Response status for {}: {}", request.getRequestURI(), response.getStatus());
}
```

---

## 4. CorsConfig — отсутствует PATCH в allowedMethods

**Файл:** `src/main/java/com/auto_payments/config/CorsConfig.java`

**Проблема:** Спецификация Section 7.1 требует:
```
allowedMethods: GET, POST, PUT, PATCH, DELETE
```

Реализовано: `GET, POST, PUT, DELETE, OPTIONS` — **PATCH отсутствует**.

**Требуется добавить PATCH:**
```java
.allowedMethods("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS")
```

---

## Сводная таблица

| # | Категория | Приоритет | Статус |
|---|-----------|-----------|--------|
| 1 | AutoPaymentPeriodValidator | HIGH | ✅ Исправлено |
| 2 | GlobalExceptionHandler — 4 обработчика | MEDIUM | ❌ |
| 3 | LoggingInterceptor — postHandle | LOW | ✅ Исправлено |
| 4 | CorsConfig — PATCH | LOW | ✅ Исправлено |
