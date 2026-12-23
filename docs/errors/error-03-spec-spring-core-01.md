# Ошибки этапа 03 — Spring Core (IoC, DI, AOP, Events)

## 1. Bug: AuditingAspect — неверная обработка возвращаемого значения

**Файл:** `src/main/java/com/auto_payments/aspect/AuditingAspect.java`

**Проблема:** Метод `logAfterSuccessfulUpdate` объявлен с параметром `AutoPayment updatedAutoPayment`, но `@AfterReturning` без правильного именованного параметра не может передать возвращаемое значение. Аннотация содержит `returning = "result"`, но имя параметра в методе — `updatedAutoPayment`, а не `result`.

**Текущий код:**
```java
@AfterReturning(
        pointcut = "execution(* com.auto_payments.service.AutoPaymentService.update*(..))",
        returning = "result"
)
public void logAfterSuccessfulUpdate(AutoPayment updatedAutoPayment) {
    log.info("Updated AutoPayment with ID: {} at: {}", updatedAutoPayment.getId(), updatedAutoPayment.getUpdatedAt());
}
```

**Исправление:**
```java
@AfterReturning(
        pointcut = "execution(* com.auto_payments.service.AutoPaymentService.update*(..))",
        returning = "result"
)
public void logAfterSuccessfulUpdate(JoinPoint joinPoint, Object result) {
    if (result instanceof AutoPayment updatedAutoPayment) {
        log.info("Updated AutoPayment with ID: {} at: {}", updatedAutoPayment.getId(), updatedAutoPayment.getUpdatedAt());
    }
}
```

---

## 2. Bug: LoggingAspect.logAfterSuccessfulServiceCall — неверная сигнатура метода

**Файл:** `src/main/java/com/auto_payments/aspect/LoggingAspect.java`

**Проблема:** Метод `logAfterSuccessfulServiceCall` принимает `Object result` как единственный параметр. Но `@AfterReturning` с `returning = "result"` требует, чтобы параметр с именем `result` был в сигнатуре, и pointcut-параметры (если есть) шли первыми. Поскольку pointcut `execution(* com.auto_payments.service.*.*(..))` не имеет именованных параметров, метод должен принимать `Object result` — это работает, НО...

**Конфликт:** `@Around` уже логирует результат, а `@AfterReturning` с `@Before` дублируют логи. Кроме того, `@AfterReturning` без `JoinPoint` не может получить имя метода.

**Исправление:** Либо убрать `@Before`/`@AfterReturning`/`@AfterThrowing` и оставить только `@Around`, либо переписать методы:

```java
@Before("execution(* com.auto_payments.service.*.*(..))")
public void logBeforeServiceCall(JoinPoint joinPoint) {
    log.info("Calling service method: {} with arguments: {}", joinPoint.getSignature().getName(), joinPoint.getArgs());
}

@AfterReturning(
        pointcut = "execution(* com.auto_payments.service.*.*(..))",
        returning = "result"
)
public void logAfterSuccessfulServiceCall(JoinPoint joinPoint, Object result) {
    log.info("Service method {} executed successfully. Result: {}", joinPoint.getSignature().getName(), result.toString());
}

@AfterThrowing(
        pointcut = "execution(* com.auto_payments.service.*.*(..))",
        throwing = "ex"
)
public void logAfterFailedServiceCall(JoinPoint joinPoint, Exception ex) {
    log.error("Service method {} failed: {}", joinPoint.getSignature().getName(), ex.getMessage());
}
```

---

## 3. Дублирование логи: @Before + @AfterReturning + @AfterThrowing + @Around

**Файл:** `src/main/java/com/auto_payments/aspect/LoggingAspect.java`

**Проблема:** Все четыре advice (`@Before`, `@AfterReturning`, `@AfterThrowing`, `@Around`) настроены на один и тот же pointcut `execution(* com.auto_payments.service.*.*(..))`. Это означает, что каждый вызов метода сервиса будет логироваться **дважды**:
- Один раз через `@Before` → `@AfterReturning`/`@AfterThrowing`
- Второй раз через `@Around`

**Исправление:** Выбрать один подход. Рекомендуется оставить `@Around` для метрик (время выполнения) и убрать `@Before`/`@AfterReturning`/`@AfterThrowing`, либо наоборот.

---

## 4. Bug: GlobalExceptionHandler.handleTransactionSystemException — неверный тип параметра

**Файл:** `src/main/java/com/auto_payments/exception/GlobalExceptionHandler.java`

**Проблема:** `@ExceptionHandler(ConflictException.class)`, но параметр метода объявлен как `TransactionSystemException ex`. Типы не совпадают — метод никогда не вызовется корректно.

**Исправление:**
```java
@ExceptionHandler(ConflictException.class)
public ResponseEntity<ErrorResponse> handleConflict(ConflictException ex) {
    // ...
}
```

---

## 5. SpEL не используется

**Проблема:** Спецификация требует использования Spring Expression Language (SpEL). В текущем коде SpEL не применяется нигде.

**Пример использования:**
```java
@Value("${app.logging.level:INFO}")
private String loggingLevel;

@Bean
@Scope(value = ConfigurableBeanFactory.SCOPE_PROTOTYPE)
public SomePrototypeBean prototypeBean() { ... }
```

---

## 6. [РЕВЬЮ 2] findAll не принимает AutoPaymentFilter

**Файл:** `src/main/java/com/auto_payments/service/AutoPaymentService.java`

**Проблема:** Метод `findAll(Pageable)` не принимает `AutoPaymentFilter`. Specification Pattern создан (`AutoPaymentSpecifications`, `AutoPaymentRepositoryImpl`), но не используется в сервисе.

**Требуется:** Изменить сигнатуру на `findAll(AutoPaymentFilter, Pageable)` и использовать `AutoPaymentRepositoryImpl.findByFilters()`.

---

## 7. [РЕВЬЮ 2] update() не проверяет restriction для COMPLETED

**Файл:** `src/main/java/com/auto_payments/service/AutoPaymentService.java`

**Проблема:** Спецификация `03-spec-spring-core-01.md` (Section 4.1) требует: "Нельзя изменить `period` у `COMPLETED` автоплатежа (Conflict)". Текущий `update()` не проверяет статус.

**Требуется:** Добавить проверку:
```java
if (request.period() != null && AutoPaymentStatus.COMPLETED == autoPayment.getStatus()) {
    throw new ConflictException("Cannot change period of COMPLETED auto payment");
}
```

---

## 8. [РЕВЬЮ 2] update() не валидирует customIntervalSeconds для CUSTOM

**Файл:** `src/main/java/com/auto_payments/service/AutoPaymentService.java`

**Проблема:** Спецификация требует: "`customIntervalSeconds` > 0 для `period == CUSTOM`". При смене period на CUSTOM валидация не происходит.

**Требуется:** Добавить валидацию:
```java
if (request.period() == Period.CUSTOM && (request.customIntervalSeconds() == null || request.customIntervalSeconds() <= 0)) {
    throw new InvalidStatusTransitionException("customIntervalSeconds must be > 0 for CUSTOM period");
}
```

---

## 9. [РЕВЬЮ 2] ApplicationEventListener только логирует

**Файл:** `src/main/java/com/auto_payments/listener/ApplicationEventListener.java`

**Проблема:** Спецификация (Section 5.3) требует:
- `onAutoPaymentCreated` — "Логирование, запись в audit log"
- `onAutoPaymentDeleted` — "Логирование, очистка кэша"
- `onStatusChanged` — "Логирование, уведомление"

Текущая реализация только делает `log.info(event.toString())`.

**Требуется:** Добавить минимальную реализацию:
- Audit log — запись в отдельную таблицу/лог
- Cache clearing — заглушка или минимальная реализация
- Notification — логирование уведомления

---

## 10. [РЕВЬЮ 2] GlobalExceptionHandler возвращает 400 вместо 500

**Файл:** `src/main/java/com/auto_payments/exception/GlobalExceptionHandler.java`

**Проблема:** Метод `handleException(Exception)` возвращает `HttpStatus.BAD_REQUEST` (400). По спецификации (Section 13) необрабатываемые исключения должны возвращать 500 Internal Server Error.

**Требуется:** Заменить `HttpStatus.BAD_REQUEST` на `HttpStatus.INTERNAL_SERVER_ERROR`.

---

## 11. [РЕВЬЮ 2] OperationService без @Transactional

**Файл:** `src/main/java/com/auto_payments/service/OperationService.java`

**Проблема:** Сервис не имеет `@Transactional(readOnly = true)`, хотя все методы read-only.

**Требуется:** Добавить `@Transactional(readOnly = true)` к классу.

---

## Сводная таблица (первичное ревью)

| # | Категория | Приоритет | Статус |
|---|-----------|-----------|--------|
| 1 | Bug: AuditingAspect | HIGH | ✅ Исправлено |
| 2 | Bug: LoggingAspect сигнатура | HIGH | ✅ Исправлено |
| 3 | Дублирование логи | MEDIUM | ✅ Исправлено |
| 4 | Bug: GlobalExceptionHandler | HIGH | ✅ Исправлено |
| 5 | SpEL не используется | LOW | ❌ |

---

## Сводная таблица (вторичное ревью)

| # | Категория | Приоритет | Статус |
|---|-----------|-----------|--------|
| 6 | findAll не принимает AutoPaymentFilter | HIGH | ❌ |
| 7 | update() не проверяет COMPLETED restriction | HIGH | ✅ Исправлено |
| 8 | update() не валидирует customIntervalSeconds для CUSTOM | HIGH | ✅ Исправлено |
| 9 | ApplicationEventListener только логирует | MEDIUM | ✅ Снято (не в спецификации 03) |
| 10 | GlobalExceptionHandler 400 вместо 500 | MEDIUM | ✅ Снято (не в спецификации 03) |
| 11 | OperationService без @Transactional | MEDIUM | ✅ Снято (не в спецификации 03) |

---

## Неактуальные / снятые замечания

| # | Тема | Причина снятия |
|---|------|----------------|
| 5 (старый) | config/AutoPaymentsConfig.java | Это тема этапа 8 (Scheduling), не Spring Core |
| 6 (старый) | @EnableAspectJAutoProxy | Spring Boot auto-configuration активирует AOP при наличии starter-aop |
| 7 (старый) | AutoPaymentRepositoryImpl закомментирован | Исправлено — заменена зависимость с AutoPaymentRepository на JpaRepository + JpaSpecificationExecutor |
| 9 (старый) | BeanPostProcessor / BeanFactoryPostProcessor | В спецификации 03-spec-spring-core-01.md нет требования их реализовывать |
