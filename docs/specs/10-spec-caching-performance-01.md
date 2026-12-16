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

### 3.1. @Async

**Конфигурация:**

```java
@Configuration
@EnableAsync
public class AsyncConfig {
    @Bean(name = "paymentExecutor")
    public Executor paymentTaskExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(5);
        executor.setMaxPoolSize(20);
        executor.setQueueCapacity(100);
        executor.setThreadNamePrefix("payment-async-");
        executor.setRejectedExecutionHandler(new ThreadPoolExecutor.CallerRunsPolicy());
        return executor;
    }
}
```

### 3.2. Async методы

```java
@Service
public class AutoPaymentExecutionService {

    @Async("paymentExecutor")
    public CompletableFuture<OperationResult> executePaymentAsync(String paymentId) {
        try {
            Operation operation = createPendingOperation(paymentId);
            boolean success = processPayment(operation);
            return CompletableFuture.completedFuture(
                success ? OperationResult.success(operation) : OperationResult.failed(operation, "Processing failed"));
        } catch (Exception e) {
            return CompletableFuture.completedFuture(OperationResult.failed(paymentId, e.getMessage()));
        }
    }

    @Async("paymentExecutor")
    public CompletableFuture<Void> batchExecutePayments(List<String> paymentIds) {
        paymentIds.forEach(this::executePaymentAsync);
        return CompletableFuture.completedFuture(null);
    }
}
```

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

### 7.2. Publisher

```java
@Service
public class RedisEventPublisher {
    private final StringRedisTemplate redisTemplate;

    public void publishAutoPaymentCreated(AutoPayment payment) {
        AutoPaymentEvent event = new AutoPaymentEvent("AUTO_PAYMENT_CREATED", payment);
        redisTemplate.convertAndSend("auto-payment:created", objectMapper.writeValueAsString(event));
    }
}
```

### 7.3. Subscriber

```java
@Service
public class AutoPaymentEventListener implements MessageListener {
    @Override
    public void onMessage(Message message, byte[] pattern) {
        String channel = new String(message.getChannel());
        String body = new String(message.getBody());

        switch (channel) {
            case "auto-payment:created" -> handleCreated(body);
            case "auto-payment:deleted" -> handleDeleted(body);
            case "auto-payment:status-changed" -> handleStatusChanged(body);
            case "auto-payment:executed" -> handleExecuted(body);
        }
    }
}
```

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
