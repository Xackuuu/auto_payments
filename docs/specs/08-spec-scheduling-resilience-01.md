# Спецификация REST API — Scheduling & Resilience

## Структура файлов проекта

```
com.auto_payments
├── config/
│   ├── SchedulingConfig.java          — @EnableScheduling, TaskScheduler
│   └── ResilienceConfig.java          — Resilience4j beans
├── scheduler/
│   ├── AutoPaymentScheduler.java      — @Scheduled методы
│   ├── CronProvider.java              — Dynamic Cron
│   └── AutoPaymentCronProvider.java   — @Bean cron provider
├── resilience/
│   ├── CircuitBreakerConfig.java      — Circuit Breaker
│   ├── RateLimiterConfig.java         — Rate Limiter
│   ├── RetryConfig.java               — Retry patterns
│   └── BulkheadConfig.java            — Bulkhead
├── controller/
│   ├── ResilienceController.java      — /api/v1/resilience/*
│   └── AutoPaymentController.java
├── service/
│   ├── AutoPaymentService.java        — @CircuitBreaker, @Retry
│   └── PaymentExecutor.java           — Executor
├── model/
│   ├── AutoPayment.java
│   └── Operation.java
├── repository/
│   ├── AutoPaymentRepository.java
│   └── OperationRepository.java
├── dto/
│   ├── CircuitBreakerStatus.java      — DTO статуса CB
│   └── ResilienceMetrics.java         — DTO метрик
└── AutoPaymentsApplication.java
```

## 1. Общие сведения

### Теория (roadmap)

- [ ] @EnableScheduling и cron expressions — синтаксис (6 полей), примеры
- [ ] Scheduling pool size — настройка количества потоков

| Параметр         | Значение                                                        |
|------------------|-----------------------------------------------------------------|
| Тема             | Scheduling & Resilience                                         |
| Подтемы roadmap  | @EnableScheduling, cron expressions, Scheduling pool size, Resilience4j (circuit breaker, rate limiter, retry, bulkhead), Graceful degradation |
| Уровень          | Senior Java — планирование и отказоустойчивость                 |

---

## 2. Scheduling

### 2.1. @EnableScheduling

**Таз на SchedulingConfig:**

**Класс:** `SchedulingConfig`
**Пакет:** `com.auto_payments.config`
**Аннотации:** `@Configuration`, `@EnableScheduling`
**Метод:** `taskScheduler()` → `ThreadPoolTaskScheduler`
**Возвращает:** настроенный `ThreadPoolTaskScheduler`
**Параметры:**
- `setPoolSize(5)` — размер пула потоков
- `setThreadNamePrefix("auto-payment-scheduler-")` — префикс имён потоков
- `setAwaitTerminationSeconds(30)` — ожидание завершения при shutdown
- `setWaitForTasksToCompleteOnShutdown(true)` — дождаться завершения задач

> **Задание:** Создать `SchedulingConfig` с `ThreadPoolTaskScheduler`.

---

### 2.2. Cron expressions (6-полевые)

```
┌───────────── second (0-59)
│ ┌───────────── minute (0-59)
│ │ ┌───────────── hour (0-23)
│ │ │ ┌───────────── day of month (1-31)
│ │ │ │ ┌───────────── month (1-12 / JAN-DEC)
│ │ │ │ │ ┌───────────── day of week (0-7 / SUN-SAT)
│ │ │ │ │ │
* * * * * *
```

### 2.3. Cron для периодов

| Period   | Cron expression              | Описание                                      |
|----------|------------------------------|-----------------------------------------------|
| `DAY`    | `0 0 0 * * *`               | Каждый день в 00:00                           |
| `WEEK`   | `0 0 0 * * 2`               | Понедельник в 00:00                           |
| `MONTH`  | `0 0 0 1 * *`               | 1-го числа в 00:00                            |
| `YEAR`   | `0 0 0 1 1 *`               | 1 января в 00:00                              |
| `CUSTOM` | Динамический                 | На основе `customIntervalSeconds`              |

---

### 2.4. Dynamic Cron

**Таз на Dynamic Cron Provider:**

**Класс:** `AutoPaymentCronProvider`
**Пакет:** `com.auto_payments.scheduler`
**Аннотация:** `@Component` (как `@Bean`)
**Метод:** `getCronFor(String paymentId)` → `String`
**Принимает:** `String paymentId`
**Возвращает:** `String` — cron expression для заданного платежа
**Логика:** Загрузить `AutoPayment` по ID → получить `period` и `customIntervalSeconds` → вернуть соответствующую cron expression.

**Метод:** `getCronForPeriod(Period period, Long intervalSeconds)` → `String`
**Принимает:** `Period`, `Long intervalSeconds`
**Возвращает:** `String` cron expression
**Логика:** Маппинг period → cron: DAY=`0 0 0 * * *`, WEEK=`0 0 0 * * 2`, MONTH=`0 0 0 1 * *`, YEAR=`0 0 0 1 1 *`, CUSTOM → вычисление из intervalSeconds.

> **Задание:** Создать `AutoPaymentCronProvider` bean для динамических cron выражений.

---

### 2.5. AutoPaymentScheduler

**Таз на `AutoPaymentScheduler`:**

**Класс:** `AutoPaymentScheduler`
**Пакет:** `com.auto_payments.scheduler`
**Аннотации:** `@Component`

**Метод:** `executeScheduledPayments()` → `void`
**Аннотация:** `@Scheduled(cron = "#{@autoPaymentCronProvider.getCronFor('default')}")`
**Логика:** Найти все активные платежи с `nextExecutionAt <= now` → выполнить через `PaymentExecutor`.

**Метод:** `executeSinglePayment(String paymentId)` → `void`
**Аннотация:** `@Scheduled(cron = "#{@autoPaymentCronProvider.getCronFor(#paymentId)}")`
**Принимает:** `String paymentId`
**Логика:** Выполнить один автоплатёж по ID.

> **Задание:** Создать `AutoPaymentScheduler` с `@Scheduled` методами.

### 2.5. Scheduling Pool Size

```yaml
spring:
  task:
    scheduling:
      pool:
        size: 5       # Количество потоков планировщика
```

**Рекомендации:**
- `size = 1` — sequential execution (по умолчанию)
- `size > 1` — parallel execution (для множества автоплатежей)
- `size = N` — где N = количество активных автоплатежей / 10

---

### Теория (roadmap)

- [ ] @EnableScheduling и cron expressions — синтаксис (6 полей), примеры (продолжение)
- [ ] Scheduling pool size — настройка количества потоков (продолжение)

## 3. Resilience4j

### 3.1. Circuit Breaker

**Состояния:**

```
CLOSED → (failures >= threshold) → OPEN → (timeout) → HALF_OPEN → (success) → CLOSED
                                    ↓ (failure)
                                   OPEN
```

| Параметр              | Значение          | Описание                                      |
|-----------------------|-------------------|-----------------------------------------------|
| `failure-rate-threshold` | 50%            | Порог срабатывания (процент ошибок)           |
| `wait-duration-in-open-state` | 30s       | Время в состоянии OPEN до HALF_OPEN           |
| `sliding-window-size`  | 10              | Размер sliding window                         |
| `sliding-window-type`  | COUNT           | Тип window (COUNT или TIME)                   |
| `minimum-number-of-calls` | 5             | Минимум вызовов для принятия решения          |
| `automatic-transition-from-open-to-half-open-enabled` | true | Автопереход в HALF_OPEN |

**Конфигурация:**

```yaml
resilience4j:
  circuitbreaker:
    instances:
      autoPaymentService:
        failure-rate-threshold: 50
        wait-duration-in-open-state: 30s
        sliding-window-size: 10
        minimum-number-of-calls: 5
        permitted-number-of-calls-in-half-open-state: 1
```

### 3.2. Rate Limiter

**Алгоритм:** Token Bucket

| Параметр              | Значение          | Описание                                      |
|-----------------------|-------------------|-----------------------------------------------|
| `limit-for-period`    | 10                | Лимит запросов за period                      |
| `limit-refresh-period`| 1s                | Период обновления токенов                     |
| `timeout-duration`    | 0s                | Таймаут ожидания токена                       |

**Конфигурация:**

```yaml
resilience4j:
  ratelimiter:
    instances:
      autoPaymentService:
        limit-for-period: 10
        limit-refresh-period: 1s
        timeout-duration: 0s
```

### 3.3. Retry

**Экспоненциальная задержка:**

```
attempt 1 → wait 1s → attempt 2 → wait 2s → attempt 3 → wait 4s → attempt 4 → FAIL
```

| Параметр              | Значение          | Описание                                      |
|-----------------------|-------------------|-----------------------------------------------|
| `max-attempts`        | 3                 | Максимум попыток                              |
| `wait-duration`       | 1s                | Начальная задержка                            |
| `enable-exponential-backoff` | true        | Экспоненциальная задержка                    |
| `exponential-backoff-multiplier` | 2         | Множитель экспоненты                         |
| `max-wait-duration`   | 10s               | Максимальная задержка                         |
| `retry-exceptions`    | RuntimeException  | Исключения для retry                          |

**Конфигурация:**

```yaml
resilience4j:
  retry:
    instances:
      autoPaymentService:
        max-attempts: 3
        wait-duration: 1s
        enable-exponential-backoff: true
        exponential-backoff-multiplier: 2
        max-wait-duration: 10s
        retry-exceptions:
          - java.lang.RuntimeException
          - java.net.SocketTimeoutException
```

### 3.4. Bulkhead

**Изоляция ресурсов:**

| Параметр              | Значение          | Описание                                      |
|-----------------------|-------------------|-----------------------------------------------|
| `max-concurrent-calls`| 20                | Максимум параллельных вызовов                 |
| `max-wait-duration`   | 100ms             | Максимальное время ожидания                   |

**Конфигурация:**

```yaml
resilience4j:
  bulkhead:
    instances:
      autoPaymentService:
        max-concurrent-calls: 20
        max-wait-duration: 100ms
```

---

### Теория (roadmap)

- [ ] Resilience4j library — интеграция с Spring Boot
- [ ] Circuit breaker — паттерн (closed → open → half-open)
- [ ] Rate limiter — ограничение запросов, token bucket algorithm
- [ ] Retry patterns — экспоненциальная задержка, максимальное количество попыток, jitter
- [ ] Bulkhead — изоляция ресурса

## 4. Graceful Degradation

### 4.1. Fallback strategies

| Сценарий                     | Fallback действие                             |
|------------------------------|-----------------------------------------------|
| Circuit breaker open         | Возврат кэшированного значения                 |
| Rate limiter exceeded        | Очередь запросов или отказ с retry-after      |
| Retry exhausted              | Логирование + создание задачи на повтор       |
| Bulkhead full                | Быстрый отказ (fail-fast)                     |

### 4.2. Fallback методы

**Таз на `PaymentExecutor` с Resilience4j:**

**Класс:** `PaymentExecutor`
**Пакет:** `com.auto_payments.resilience`
**Аннотация:** `@Service`

**Метод 1:** `executePayment(String paymentId)` → `OperationResult`
**Принимает:** `String paymentId`
**Возвращает:** `OperationResult`
**Аннотация:** `@CircuitBreaker(name = "autoPaymentService", fallbackMethod = "executePaymentFallback")`
**Логика:** Выполняет платёж через `paymentExecutor.execute(paymentId)`. При open circuit → fallback.

**Метод 1 (fallback):** `executePaymentFallback(String paymentId, CircuitBreakerOpenException ex)` → `OperationResult`
**Принимает:** `String paymentId`, `CircuitBreakerOpenException`
**Возвращает:** `OperationResult.pending(paymentId)`
**Логика:** Логирование + возврат статуса PENDING.

---

**Метод 2:** `executePaymentWithRateLimit(String paymentId)` → `OperationResult`
**Принимает:** `String paymentId`
**Возвращает:** `OperationResult`
**Аннотация:** `@RateLimiter(name = "autoPaymentService", fallbackMethod = "rateLimitFallback")`

**Метод 2 (fallback):** `rateLimitFallback(String paymentId, RateLimiterFullException ex)` → `OperationResult`
**Возвращает:** `OperationResult.queued(paymentId)`

---

**Метод 3:** `executePaymentWithRetry(String paymentId)` → `OperationResult`
**Принимает:** `String paymentId`
**Возвращает:** `OperationResult`
**Аннотация:** `@Retry(name = "autoPaymentService", fallbackMethod = "retryFallback")`

**Метод 3 (fallback):** `retryFallback(String paymentId, Exception ex)` → `OperationResult`
**Возвращает:** `OperationResult.failed(paymentId, ex.getMessage())`

> **Задание:** Создать `PaymentExecutor` с 3 методами + fallback для каждого. Создать `OperationResult` DTO с фабричными методами `pending()`, `queued()`, `failed()`.

---

### 4.3. DTO OperationResult

**Таз на `OperationResult`:**

**Класс:** `OperationResult`
**Пакет:** `com.auto_payments.resilience`
**Поля:**

| Поле | Тип | Nullable | Описание |
|------|-----|----------|----------|
| `paymentId` | `String` | Нет | ID платежа |
| `status` | `String` | Нет | Результат (PENDING, QUEUED, FAILED, SUCCESS) |
| `errorMessage` | `String` | Да | Сообщение об ошибке |

**Статические фабричные методы:**

| Метод | Возвращает | Описание |
|-------|-----------|----------|
| `pending(String paymentId)` | `OperationResult` | Статус PENDING |
| `queued(String paymentId)` | `OperationResult` | Статус QUEUED |
| `failed(String paymentId, String message)` | `OperationResult` | Статус FAILED с сообщением |
| `success(String paymentId)` | `OperationResult` | Статус SUCCESS |

---

### Теория (roadmap)

- [ ] Graceful degradation — fallback стратегии
- [ ] Health checks и readiness probes — как circuit breaker влияет на health endpoint

## 5. Health Checks

### 5.1. Circuit Breaker health

```json
{
  "status": "UP",
  "components": {
    "circuitBreakers": {
      "status": "UP",
      "details": {
        "autoPaymentService": {
          "state": "CLOSED",
          "failureRate": 10,
          "numCalls": 100,
          "numFailedCalls": 10
        }
      }
    }
  }
}
```

### 5.2. Readiness Probe

| Состояние CB   | Readiness | Описание                              |
|----------------|-----------|---------------------------------------|
| `CLOSED`       | UP        | Сервис готов принимать запросы        |
| `HALF_OPEN`    | UP        | Сервис тестируется                    |
| `OPEN`         | DOWN      | Сервис не готов (все запросы отклоняются) |

---

### Теория (roadmap)

- [ ] Health checks и readiness probes — как circuit breaker влияет на health endpoint (продолжение)

## 6. Эндпоинты для управления

### 6.1. Эндпоинт получения состояния Resilience4j

**Таз на `ResilienceController`:**

**Класс:** `ResilienceController`
**Пакет:** `com.auto_payments.controller`
**Mapping:** `@RequestMapping("/api/v1/resilience")`

**Метод 1:** `getCircuitBreakerStatus()` → `ResponseEntity<ResilienceMetrics>`
**HTTP:** `GET /api/v1/resilience/circuit-breakers`
**Возвращает:** `ResponseEntity<ResilienceMetrics>`
**Логика:** Получить метрики всех circuit breakers через `CircuitBreakerRegistry`. Вернуть список с state, failureRate, numCalls, numFailedCalls, slowCallRate.

**Метод 2:** `getRateLimiterStatus()` → `ResponseEntity<List<RateLimiterStatus>>`
**HTTP:** `GET /api/v1/resilience/rate-limiters`
**Возвращает:** `ResponseEntity<List<RateLimiterStatus>>`
**Логика:** Получить метрики всех rate limiter'ов через `RateLimiterRegistry`. Вернуть список с availablePermissions, limitForPeriod.

---

### 6.2. DTO ResilienceMetrics

**Таз на `ResilienceMetrics`:**

**Класс:** `ResilienceMetrics`
**Пакет:** `com.auto_payments.dto`
**Поля:**

| Поле | Тип | Описание |
|------|-----|----------|
| `circuitBreakers` | `List<CircuitBreakerStatus>` | Список CB |
| `rateLimiters` | `List<RateLimiterStatus>` | Список RL |

**Класс:** `CircuitBreakerStatus`
**Поля:**

| Поле | Тип | Описание |
|------|-----|----------|
| `name` | `String` | Имя CB |
| `state` | `String` | CLOSED/OPEN/HALF_OPEN |
| `failureRate` | `Double` | Процент ошибок |
| `numCalls` | `Integer` | Общее число вызовов |
| `numFailedCalls` | `Integer` | Число ошибок |
| `slowCallRate` | `Double` | Процент медленных вызовов |

**Класс:** `RateLimiterStatus`
**Поля:**

| Поле | Тип | Описание |
|------|-----|----------|
| `name` | `String` | Имя RL |
| `availablePermissions` | `Integer` | Доступные разрешения |
| `limitForPeriod` | `Integer` | Лимит за период |

---

### 6.3. Эндпоинт сброса Circuit Breaker

**Метод 3:** `resetCircuitBreaker(String name)` → `ResponseEntity<CircuitBreakerStatus>`
**HTTP:** `POST /api/v1/resilience/circuit-breakers/{name}/reset`
**Принимает:** `@PathVariable String name`
**Возвращает:** `ResponseEntity<CircuitBreakerStatus>`
**Логика:** Вызвать `circuitBreakerRegistry.circuitBreaker(name).reset()`. Вернуть обновлённый статус.

> **Задание:** Создать `ResilienceController` с методами получения статуса и сброса CB/RL. Создать DTO `ResilienceMetrics`, `CircuitBreakerStatus`, `RateLimiterStatus`.

---

## 7. Enum-значения

### Period

`DAY`, `WEEK`, `MONTH`, `YEAR`, `CUSTOM`

### AutoPaymentStatus

`ACTIVE`, `PAUSED`, `COMPLETED`, `FAILED`

### OperationStatus

`PENDING`, `SUCCESS`, `FAILED`

---

## 8. HTTP-статусы (сводка)

| Код   | Значение                        |
|-------|---------------------------------|
| 200   | OK                              |
| 201   | Created                         |
| 204   | No Content                      |
| 400   | Bad Request                     |
| 404   | Not Found                       |
| 409   | Conflict                        |
| 422   | Unprocessable Entity            |
| 429   | Too Many Requests (Rate Limiter) |
| 500   | Internal Server Error           |
| 503   | Service Unavailable (Circuit Breaker OPEN) |
