# Спецификация REST API — Caching & Performance

## Структура файлов проекта

```
com.auto_payments
├── config/
│   ├── CachingConfig.java             — @EnableCaching, Caffeine, Redis
│   ├── RedisConfig.java               — Lettuce, CacheManager
│   └── AsyncConfig.java               — @EnableAsync, ThreadPoolTaskExecutor
├── cache/
│   ├── CacheNames.java                — Константы имен кэшей
│   └── CacheEvictService.java         — Сервис очистки кэша
├── async/
│   ├── PaymentExecutionAsyncService.java — @Async execution
│   └── BatchExecutionService.java     — Batch processing
├── redis/
│   ├── RedisEventPublisher.java       — Pub/Sub publisher
│   └── RedisEventListener.java        — Pub/Sub listener (MessageListener)
├── model/
│   ├── AutoPayment.java
│   └── Operation.java
├── repository/
│   ├── AutoPaymentRepository.java
│   └── OperationRepository.java
├── service/
│   ├── AutoPaymentService.java        — @Cacheable, @CacheEvict
│   └── OperationService.java
├── controller/
│   ├── AutoPaymentController.java
│   └── BatchController.java           — /api/v1/auto-payments/batch/*
├── dto/
│   ├── BatchExecutionRequest.java     — DTO batch
│   └── BatchExecutionResponse.java    — DTO ответа
└── AutoPaymentsApplication.java
```

## 1. Общие сведения

| Параметр         | Значение                                                        |
|------------------|-----------------------------------------------------------------|
| Тема             | Caching & Performance                                           |
| Подтемы roadmap  | Caching L1/L2/Redis, Async processing, Connection pooling, Lazy vs Eager loading, Batch processing, Compression, Redis TTL, Pub/Sub |
| Уровень          | Senior Java — оптимизация производительности                    |

---

### Теория (roadmap)

- [ ] Caching strategies (L1, L2 cache, Redis) (глубоко)
- [ ] Redis: data types, persistence (RDB, AOF), pub/sub, clustering

## 2. Caching Strategies

### 2.1. L1 Cache — Caffeine (JVM)

**Зависимости:**

```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-cache</artifactId>
</dependency>
<dependency>
    <groupId>com.github.ben-manes.caffeine</groupId>
    <artifactId>caffeine</artifactId>
</dependency>
```

**Конфигурация:**

```yaml
spring:
  cache:
    type: caffeine
    caffeine:
      spec: maximumSize=10000,expireAfterWrite=30m,recordStats
```

| Параметр             | Значение          | Описание                                      |
|----------------------|-------------------|-----------------------------------------------|
| `maximumSize`        | 10000             | Максимум записей в кэше                       |
| `expireAfterWrite`   | 30m               | TTL после записи                              |
| `recordStats`        | true              | Сбор статистики (hit/miss ratio)              |

**Аннотации:**

```java
@Cacheable(value = "autoPayments", key = "#id")
public Optional<AutoPayment> findById(String id) { ... }

@CachePut(value = "autoPayments", key = "#result.id")
public AutoPayment update(AutoPayment payment) { ... }

@CacheEvict(value = "autoPayments", key = "#id")
public void delete(String id) { ... }

@Caching(
    evict = {
        @CacheEvict(value = "autoPayments", key = "#id"),
        @CacheEvict(value = "operations", allEntries = true)
    }
)
public void deleteWithOperations(String id) { ... }
```

### 2.2. L2 Cache — Redis (distributed)

**Зависимости:**

```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-data-redis</artifactId>
</dependency>
```

**Конфигурация:**

```yaml
spring:
  data:
    redis:
      host: ${REDIS_HOST:localhost}
      port: ${REDIS_PORT:6379}
      password: ${REDIS_PASSWORD:}
      timeout: 3000ms
      lettuce:
        pool:
          max-active: 8
          max-idle: 8
          min-idle: 2
          max-wait: -1ms
```

**Connection Pool (Lettuce):**

| Параметр         | Значение          | Описание                                      |
|------------------|-------------------|-----------------------------------------------|
| `max-active`     | 8                 | Максимум подключений                          |
| `max-idle`       | 8                 | Максимум idle подключений                     |
| `min-idle`       | 2                 | Минимум idle подключений                      |
| `max-wait`       | -1ms              | Бесконечное ожидание                          |

### 2.3. Redis vs Caffeine

| Критерий           | Caffeine (L1)           | Redis (L2)              |
|--------------------|-------------------------|-------------------------|
| Location           | JVM heap                | Separate server         |
| Speed              | ~1ns                    | ~1ms (network)          |
| Sharing            | No (per-instance)       | Yes (distributed)       |
| Persistence        | No                      | Yes (RDB/AOF)           |
| Use case           | Hot data, frequent access | Cross-instance cache |

---

### Теория (roadmap)

- [ ] Async processing и non-blocking I/O

## 3. Async Processing

### 3.1. @Async — Конфигурация

**Таз на AsyncConfig:**

**Класс:** `AsyncConfig`
**Пакет:** `com.auto_payments.config`
**Аннотации:** `@Configuration`, `@EnableAsync`

**Метод:** `paymentTaskExecutor()` → `Executor`
**Возвращает:** `ThreadPoolTaskExecutor`
**Параметры:**

| Параметр | Значение | Описание |
|----------|----------|----------|
| `corePoolSize` | 5 | Минимум потоков |
| `maxPoolSize` | 20 | Максимум потоков |
| `queueCapacity` | 100 | Ёмкость очереди |
| `threadNamePrefix` | "payment-async-" | Префикс имён потоков |
| `rejectedExecutionHandler` | `CallerRunsPolicy` | Политика отклонённых задач |

> **Задание:** Создать `AsyncConfig` с `ThreadPoolTaskExecutor` bean.

---

### 3.2. Async методы

**Таз на `AutoPaymentExecutionService`:**

**Класс:** `AutoPaymentExecutionService`
**Пакет:** `com.auto_payments.async`
**Аннотация:** `@Service`

**Метод 1:** `executePaymentAsync(String paymentId)` → `CompletableFuture<OperationResult>`
**Принимает:** `String paymentId`
**Возвращает:** `CompletableFuture<OperationResult>`
**Аннотация:** `@Async("paymentExecutor")`
**Логика:** Создать `PENDING` операцию → выполнить платёж → вернуть `OperationResult.success()` или `OperationResult.failed()`.

**Метод 2:** `batchExecutePayments(List<String> paymentIds)` → `CompletableFuture<Void>`
**Принимает:** `List<String> paymentIds`
**Возвращает:** `CompletableFuture<Void>`
**Аннотация:** `@Async("paymentExecutor")`
**Логика:** Для каждого paymentId вызвать `executePaymentAsync()`.

> **Задание:** Создать async-сервис с методами executePaymentAsync и batchExecutePayments.

---

### 3.3. CompletableFuture — Справочник операций

| Метод | Описание |
|-------|----------|
| `completedFuture(result)` | Успешный результат |
| `failedFuture(exception)` | Исключение |
| `exceptionally(fn)` | Обработка исключения |
| `thenApply(fn)` | Трансформация результата |
| `thenAccept(fn)` | Обработка результата (void) |
| `join()` | Блокирующее ожидание |

> **Задание:** Использовать эти операции в async-методах.

---

### 3.4. BatchExecutionService

**Таз на `BatchExecutionService`:**

**Класс:** `BatchExecutionService`
**Пакет:** `com.auto_payments.async`
**Аннотация:** `@Service`

**Метод:** `executeBatch(List<String> paymentIds, int chunkSize)` → `CompletableFuture<BatchExecutionResponse>`
**Принимает:** `List<String> paymentIds`, `int chunkSize`
**Возвращает:** `CompletableFuture<BatchExecutionResponse>`
**Логика:** Разбить список на чанки по `chunkSize` (50). Для каждого чанка выполнить параллельно. Собрать результаты в `BatchExecutionResponse`.

> **Задание:** Создать batch-сервис с чанк-обработкой.

---

### 3.5. BatchController

**Таз на `BatchController`:**

**Класс:** `BatchController`
**Пакет:** `com.auto_payments.controller`
**Mapping:** `@RequestMapping("/api/v1/auto-payments/batch")`

**Метод:** `executeBatch(BatchExecutionRequest request)` → `ResponseEntity<BatchExecutionResponse>`
**HTTP:** `POST /api/v1/auto-payments/batch/execute`
**Принимает:** `BatchExecutionRequest` (с полем `paymentIds`)
**Возвращает:** `ResponseEntity<BatchExecutionResponse>`
**Логика:** Передать `paymentIds` в `batchExecutionService.executeBatch()`. Вернуть результат.

**DTO `BatchExecutionRequest`:**

| Поле | Тип | Nullable | Описание |
|------|-----|----------|----------|
| `paymentIds` | `List<String>` | Нет | Список ID платежей |

**DTO `BatchExecutionResponse`:**

| Поле | Тип | Nullable | Описание |
|------|-----|----------|----------|
| `batchId` | `String` | Нет | ID батча |
| `total` | `Integer` | Нет | Общее количество |
| `results` | `List<BatchResult>` | Нет | Результаты |

**DTO `BatchResult`:**

| Поле | Тип | Nullable | Описание |
|------|-----|----------|----------|
| `paymentId` | `String` | Нет | ID платежа |
| `status` | `String` | Нет | SUCCESS/FAILED |
| `operationId` | `String` | Да | ID операции |
| `errorMessage` | `String` | Да | Сообщение об ошибке |

> **Задание:** Создать контроллер и DTO для batch execution.

### 3.3. CompletableFuture

| Метод                    | Описание                                      |
|--------------------------|-----------------------------------------------|
| `completedFuture(result)`| Успешный результат                            |
| `failedFuture(exception)`| Исключение                                    |
| `exceptionally(fn)`      | Обработка исключения                          |
| `thenApply(fn)`          | Трансформация результата                      |
| `thenAccept(fn)`         | Обработка результата (без возврата)           |
| `join()`                 | Блокирующее ожидание результата               |

---

### Теория (roadmap)

- [ ] Batch processing

## 4. Batch Processing

### 4.1. Batch execution

```
GET /api/v1/auto-payments/batch/execute
```

**Тело запроса:**

```json
{
  "paymentIds": ["id-1", "id-2", "id-3"]
}
```

**Ответ — `200 OK`:**

```json
{
  "batchId": "batch-001",
  "total": 3,
  "results": [
    {
      "paymentId": "id-1",
      "status": "SUCCESS",
      "operationId": "op-001"
    },
    {
      "paymentId": "id-2",
      "status": "FAILED",
      "errorMessage": "Insufficient funds"
    }
  ]
}
```

### 4.2. Batch chunk processing

| Параметр         | Значение          | Описание                                      |
|------------------|-------------------|-----------------------------------------------|
| `chunkSize`      | 50                | Размер чанка                                  |
| `maxBatchSize`   | 500               | Максимум в одном batch                        |
| `timeout`        | 60s               | Таймаут batch execution                       |

---

### Теория (roadmap)

- [ ] Compression (GZIP, Brotli)

## 5. Compression

### 5.1. GZIP Compression

```yaml
server:
  compression:
    enabled: true
    mime-types: application/json,application/xml,text/html,text/plain
    min-response-size: 1024
```

| Параметр             | Значение                                    |
|----------------------|---------------------------------------------|
| `enabled`            | true                                        |
| `mime-types`         | JSON, XML, HTML, plain text                 |
| `min-response-size`  | 1024 bytes (1 KB)                           |

### 5.2. Compression Response

```
Response Headers:
Content-Encoding: gzip
Content-Type: application/json
Content-Length: 512  (compressed size)
```

---

### Теория (roadmap)

- [ ] Lazy vs Eager loading

## 6. Lazy vs Eager Loading

### 6.1. Рекомендации

| Связь                  | Fetch Type | Обоснование                           |
|------------------------|------------|---------------------------------------|
| `@ManyToOne`           | `LAZY`     | Редко нужны данные родителя           |
| `@OneToMany`           | `LAZY`     | **Всегда LAZY** (риск N+1 при EAGER) |
| `@OneToOne`            | `LAZY`     | Зависит от использования              |

### 6.2. Контроль загрузки

| Метод                    | Описание                                      |
|--------------------------|-----------------------------------------------|
| `JOIN FETCH`             | Явный JOIN в запросе                          |
| `@EntityGraph`           | Динамическая загрузка связанных объектов       |
| `@BatchSize(size=25)`    | Batch loading                                 |
| `@LazyCollection(LAZY)`  | Принудительная ленивая загрузка                 |

---

### Теория (roadmap)

- [ ] Redis: data types, persistence (RDB, AOF), pub/sub, clustering (Pub/Sub)

## 7. Redis Pub/Sub

### 7.1. Pub/Sub для уведомлений

**Каналы:**

| Channel                        | Описание                                      |
|--------------------------------|-----------------------------------------------|
| `auto-payment:created`         | Новое создание автоплатежа                    |
| `auto-payment:deleted`         | Удаление автоплатежа                          |
| `auto-payment:status-changed`  | Изменение статуса                             |
| `auto-payment:executed`        | Выполнение автоплатежа                        |

### 7.2. Redis Event Publisher

**Таз на `RedisEventPublisher`:**

**Класс:** `RedisEventPublisher`
**Пакет:** `com.auto_payments.redis`
**Аннотация:** `@Service`
**Зависимости:** `StringRedisTemplate`, `ObjectMapper`

**Метод:** `publishAutoPaymentCreated(AutoPayment payment)` → `void`
**Принимает:** `AutoPayment payment`
**Логика:** Создать `AutoPaymentEvent` с типом `AUTO_PAYMENT_CREATED` → сериализовать в JSON → отправить через `redisTemplate.convertAndSend("auto-payment:created", json)`.

**Метод:** `publishAutoPaymentDeleted(String paymentId)` → `void`
**Принимает:** `String paymentId`
**Логика:** Отправить событие `AUTO_PAYMENT_DELETED` в канал `auto-payment:deleted`.

**Метод:** `publishAutoPaymentStatusChanged(String paymentId, AutoPaymentStatus newStatus)` → `void`
**Принимает:** `String paymentId`, `AutoPaymentStatus newStatus`
**Логика:** Отправить событие `AUTO_PAYMENT_STATUS_CHANGED` в канал `auto-payment:status-changed`.

**Метод:** `publishAutoPaymentExecuted(String paymentId, String operationId)` → `void`
**Принимает:** `String paymentId`, `String operationId`
**Логика:** Отправить событие `AUTO_PAYMENT_EXECUTED` в канал `auto-payment:executed`.

> **Задание:** Создать `RedisEventPublisher` с методами для каждого типа событий.

---

### 7.3. Redis Event Listener

**Таз на `AutoPaymentEventListener`:**

**Класс:** `AutoPaymentEventListener`
**Пакет:** `com.auto_payments.redis`
**Аннотация:** `@Service`
**Реализует:** `MessageListener`
**Зависимости:** `AutoPaymentService`

**Метод:** `onMessage(Message message, byte[] pattern)` → `void`
**Принимает:** `Message` (channel + body), `byte[] pattern`
**Логика:** Извлечь channel и body → switch по channel → вызвать соответствующий handler.

**Метод:** `handleCreated(String body)` → `void`
**Принимает:** `String body` (JSON)
**Логика:** Десериализовать → обработать событие создания.

**Метод:** `handleDeleted(String body)` → `void`
**Метод:** `handleStatusChanged(String body)` → `void`
**Метод:** `handleExecuted(String body)` → `void`

> **Задание:** Создать `MessageListener` для обработки Redis Pub/Sub событий.

---

### 7.4. AutoPaymentEvent DTO

**Таз на `AutoPaymentEvent`:**

**Класс:** `AutoPaymentEvent`
**Пакет:** `com.auto_payments.dto`

| Поле | Тип | Nullable | Описание |
|------|-----|----------|----------|
| `eventType` | `String` | Нет | Тип события |
| `eventId` | `String` | Нет | UUID события |
| `timestamp` | `LocalDateTime` | Нет | Время события |
| `payload` | `Map<String, Object>` | Нет | Данные события |
| `metadata` | `Map<String, String>` | Да | Метаданные |

> **Задание:** Создать DTO для событий Redis Pub/Sub.

---

### 7.5. CacheService

**Таз на `CacheService`:**

**Класс:** `CacheService`
**Пакет:** `com.auto_payments.cache`
**Аннотация:** `@Service`

**Метод:** `getAutoPayment(String id)` → `Optional<AutoPayment>`
**Принимает:** `String id`
**Возвращает:** `Optional<AutoPayment>`
**Логика:** Проверить Caffeine кэш → если нет → проверить Redis → если нет → запросить из БД → сохранить в кэш.

**Метод:** `putAutoPayment(AutoPayment payment)` → `void`
**Принимает:** `AutoPayment payment`
**Логика:** Сохранить в Caffeine (TTL 30m) и Redis (TTL 30m).

**Метод:** `evictAutoPayment(String id)` → `void`
**Принимает:** `String id`
**Логика:** Удалить из Caffeine и Redis.

> **Задание:** Создать абстракцию кэширования с L1 (Caffeine) + L2 (Redis).

---

### 7.6. CachingConfig

**Таз на `CachingConfig`:**

**Класс:** `CachingConfig`
**Пакет:** `com.auto_payments.config`
**Аннотации:** `@Configuration`, `@EnableCaching`

**Метод:** `caffeineCacheManager()` → `CacheManager`
**Возвращает:** `CaffeineCacheManager`
**Параметры:** `maximumSize=10000`, `expireAfterWrite=30m`, `recordStats=true`

**Метод:** `redisCacheManager(RedisConnectionFactory factory)` → `CacheManager`
**Возвращает:** `RedisCacheManager`
**Параметры:** TTL для `autoPayments` = 30m, для `operations` = 5m

> **Задание:** Создать конфигурацию кэшей Caffeine и Redis.

---

### Теория (roadmap)

- [ ] Redis: data types, persistence (RDB, AOF), pub/sub, clustering (TTL)

## 8. Redis TTL

### 8.1. TTL для кэшированных данных

| Кэш                    | TTL           | Обоснование                                   |
|------------------------|---------------|-----------------------------------------------|
| `autoPayments`         | 30 минут      | Данные меняются редко                         |
| `operations`           | 5 минут       | Операции часто обновляются                    |
| `userSessions`         | 24 часа       | Session duration                              |
| `rateLimiter`          | 1 секунда     | Rate limiting window                          |

### 8.2. Redis Data Types

| Type         | Когда использовать                            | Пример                                  |
|--------------|-----------------------------------------------|-----------------------------------------|
| `String`     | Простые значения, кэш                         | `autoPayment:{id}` → JSON               |
| `Hash`       | Объекты с полями                              | `user:{id}` → {username, email, role}   |
| `List`       | Ordered collection                            | `notifications:{userId}` → list         |
| `Set`        | Unique collection                             | `activePaymentIds` → set                |
| `Sorted Set` | Ordered unique collection                     | `leaderboard` → sorted by score         |

---

### Теория (roadmap)

- [ ] Load testing metrics — RPS, latency (p95, p99), throughput, error rate, percentiles

## 9. HTTP-статусы (сводка)

| Код   | Значение                        |
|-------|---------------------------------|
| 200   | OK                              |
| 201   | Created                         |
| 204   | No Content                      |
| 400   | Bad Request                     |
| 404   | Not Found                       |
| 409   | Conflict                        |
| 422   | Unprocessable Entity            |
| 500   | Internal Server Error           |
