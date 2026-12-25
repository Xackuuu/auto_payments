# Спецификация REST API — Advanced (Reactive + GraalVM)

## Структура файлов проекта

```
com.auto_payments
├── config/
│   ├── WebFluxConfig.java               — RouterFunction, functional endpoints
│   ├── ReactiveSecurityConfig.java      — Reactive SecurityFilterChain
│   └── NativeImageConfig.java           — GraalVM reflection config
├── reactive/
│   ├── ReactiveHandler.java             — Functional handlers (Mono/Flux)
│   ├── ReactiveService.java             — Reactive service layer
│   └── BackpressureHandler.java         — onBackpressureBuffer/drop
├── r2dbc/
│   ├── ReactiveRepository.java          — ReactiveCrudRepository
│   └── R2DBCConfig.java                 — R2DBC connection
├── scheduler/
│   ├── ReactiveScheduler.java           — @Scheduled with Mono/Flux
│   └── TaskSchedulerConfig.java         — ThreadPoolTaskScheduler
├── model/
│   ├── AutoPayment.java
│   └── Operation.java
├── repository/
│   ├── AutoPaymentReactiveRepository.java — ReactiveCrudRepository
│   └── OperationReactiveRepository.java
├── service/
│   ├── AutoPaymentReactiveService.java  — Mono/Flux operations
│   └── PaymentExecutor.java             — Async execution
├── controller/
│   └── ReactiveRouterConfig.java        — RouterFunction beans
├── dto/
│   ├── AutoPaymentCreateRequest.java
│   └── AutoPaymentResponse.java
├── graalvm/
│   ├── reflect-config.json              — Reflection configuration
│   └── resource-config.json             — Resource access
└── AutoPaymentsApplication.java
```

## 1. Общие сведения

| Параметр         | Значение                                                        |
|------------------|-----------------------------------------------------------------|
| Тема             | Advanced — Reactive Programming + Native & GraalVM              |
| Подтемы roadmap  | Spring WebFlux, Project Reactor (Mono/Flux), Backpressure, Schedulers, Native compilation, Performance characteristics |
| Уровень          | Senior Java — реактивное программирование и native images       |

---

### Теория (roadmap)

- [ ] Reactive Manifesto (глубоко)
- [ ] Reactive Streams (Publisher, Subscriber, Subscription, Processor)
- [ ] Project Reactor (Mono, Flux) (глубоко)
- [ ] Schedulers и thread pools в reactive
- [ ] Mixing reactive и imperative code

## 2. Reactive Programming

### 2.1. Reactive Manifesto

| Характеристика   | Описание                                      |
|------------------|-----------------------------------------------|
| `Responsive`     | Система реагирует вовремя                    |
| `Resilient`      | Система реагирует на ошибки                   |
| `Elastic`        | Система масштабируется под нагрузкой          |
| `Message-driven` | Система асинхронна через messages             |

### 2.2. Reactive Streams

**Spec:** Publisher → Subscriber, async, non-blocking, backpressure

```
Publisher ──(onSubscribe)──> Subscriber
    │
    ├─(request(n))────────> Subscriber  (backpressure: "дай мне n элементов")
    │
    ├─(onNext(item))──────> Subscriber
    ├─(onNext(item))──────> Subscriber
    ├─(onComplete)────────> Subscriber
    │
    └─(onError(error))────> Subscriber  (при ошибке)
```

**Interfaces:**

| Interface              | Описание                                      |
|------------------------|-----------------------------------------------|
| `Publisher<T>`         | Источник данных (emit items)                  |
| `Subscriber<T>`        | Потребитель данных (process items)            |
| `Subscription`         | Связь Publisher ↔ Subscriber (request/cancel) |
| `Processor<T,R>`       | И Publisher, и Subscriber                     |

### 2.3. Project Reactor

**Core types:**

| Type       | Описание                                      | Пример                                    |
|------------|-----------------------------------------------|-------------------------------------------|
| `Mono<T>`  | 0 или 1 элемент                               | `Mono<AutoPayment>` — найти по ID         |
| `Flux<T>`  | 0, 1 или N элементов                          | `Flux<AutoPayment>` — список платежей     |

### 2.4. Mono Operations

```java
// Creation
Mono.just(payment)                    // Emit single item
Mono.empty()                          // Empty mono
Mono.never()                          // Never completes
Mono.fromCallable(() -> findById())   // From blocking call
Mono.fromFuture(completableFuture)    // From CompletableFuture

// Transformation
Mono<AutoPayment> mono = Mono.just(payment)
    .map(p -> p.getName())            // Transform
    .flatMap(p -> findOperations(p))  // Async chain
    .switchIfEmpty(Mono.empty())      // Fallback
    .defaultIfEmpty(defaultPayment);  // Default value

// Filtering
Mono<AutoPayment> mono = Mono.just(payment)
    .filter(p -> p.isActive())        // Filter
    .take(1)                          // Take first
    .timeout(Duration.ofSeconds(5));  // Timeout

// Error handling
Mono<AutoPayment> mono = Mono.just(payment)
    .onErrorResume(e -> fallbackPayment())  // Fallback
    .onErrorReturn(defaultPayment);          // Return on error
    .doOnError(e -> log.error(e.getMessage())); // Side effect
```

### 2.5. Flux Operations

```java
// Creation
Flux.just(p1, p2, p3)                       // Emit items
Flux.fromIterable(list)                     // From collection
Flux.fromStream(stream)                     // From stream
Flux.interval(Duration.ofSeconds(1))        // Timed sequence
Flux.generate(() -> 0, (state, sink) -> {   // Generate
    sink.next(state + 1);
    return state + 1;
});

// Transformation
Flux<AutoPayment> flux = Flux.fromIterable(payments)
    .map(p -> p.getName())                  // Transform
    .flatMap(p -> findOperations(p))        // Async chain (parallel)
    .concatMap(p -> findOperations(p))      // Async chain (sequential)
    .buffer(10)                             // Batch of 10
    .window(5)                              // Window of 5
    .distinct()                             // Unique items
    .distinctUntilChanged();                // Unique consecutive

// Filtering
Flux<AutoPayment> flux = Flux.fromIterable(payments)
    .filter(p -> p.isActive())              // Filter
    .take(10)                               // Take first 10
    .takeUntil(p -> p.isExpired())          // Take until condition
    .skip(5)                                // Skip first 5
    .debounce(Duration.ofMillis(500))       // Debounce
    .sample(Duration.ofSeconds(1));         // Sample

// Combination
Flux<AutoPayment> combined = Flux.merge(payments1, payments2)    // Merge
Flux<AutoPayment> zip = Flux.zip(payments1, payments2)           // Zip
Flux<AutoPayment> concat = Flux.concat(payments1, payments2)     // Concatenate
Flux<AutoPayment> startWith = payments1.startWith(defaultPayment) // Start with
```

### 2.6. Schedulers

| Scheduler                    | Описание                                      |
|------------------------------|-----------------------------------------------|
| `Schedulers.boundedElastic()` | Elastic pool (blocking ops)                  |
| `Schedulers.parallel()`       | CPU-bound (N cores)                          |
| `Schedulers.single()`         | Single thread                                |
| `Schedulers.elastic()`        | Unbounded pool (I/O)                         |
| `Schedulers.immediate()`      | Current thread                               |
| `Schedulers.fromExecutor()`   | Custom executor                              |

**Примеры:**

```java
// Blocking call on boundedElastic
Mono<AutoPayment> mono = Mono.fromCallable(() -> blockingCall())
    .subscribeOn(Schedulers.boundedElastic());

// CPU-bound on parallel
Flux<AutoPayment> flux = Flux.fromIterable(payments)
    .parallel()
    .runOn(Schedulers.parallel())
    .map(this::calculateTax)
    .sequential();

// Custom scheduler
ScheduledExecutorService scheduler = Executors.newScheduledThreadPool(5);
flux.subscribeOn(Schedulers.fromExecutor(scheduler));
```

---

### Теория (roadmap)

- [ ] Spring WebFlux
- [ ] Mixing reactive и imperative code (практика)

## 3. Spring WebFlux

### 3.1. Architecture

```
Request → DispatcherHandler
    → RouterFunction (routing)
    → HandlerFunction (processing)
    → Response (async, non-blocking)
```

### 3.2. Functional Endpoints — RouterFunction

**Таз на `RoutingConfig`:**

**Класс:** `RoutingConfig`
**Пакет:** `com.auto_payments.config`
**Аннотации:** `@Configuration`

**Метод:** `routes(AutoPaymentHandler handler)` → `RouterFunction<ServerResponse>`
**Принимает:** `AutoPaymentHandler`
**Возвращает:** `RouterFunction<ServerResponse>`
**Логика:** Определить 6 route:

| HTTP | Path | Handler метод |
|------|------|---------------|
| `POST` | `/api/v1/auto-payments` | `handler::create` |
| `GET` | `/api/v1/auto-payments/{id}` | `handler::findById` |
| `GET` | `/api/v1/auto-payments` | `handler::findAll` |
| `PUT` | `/api/v1/auto-payments/{id}` | `handler::update` |
| `DELETE` | `/api/v1/auto-payments/{id}` | `handler::delete` |
| `PATCH` | `/api/v1/auto-payments/{id}/status` | `handler::updateStatus` |

> **Задание:** Создать `RouterFunction` с 6 route definitions.

---

### 3.3. Handler — Functional Endpoints

**Таз на `AutoPaymentHandler`:**

**Класс:** `AutoPaymentHandler`
**Пакет:** `com.auto_payments.reactive`
**Аннотация:** `@Component`
**Зависимости:** `AutoPaymentReactiveService`

**Метод 1:** `create(ServerRequest request)` → `Mono<ServerResponse>`
**Логика:** `request.bodyToMono(AutoPaymentCreateRequest.class)` → `flatMap(service::create)` → `ServerResponse.created()` с телом ответа.

**Метод 2:** `findById(ServerRequest request)` → `Mono<ServerResponse>`
**Логика:** Извлечь `id` из path → `service.findById(id)` → `ServerResponse.ok()` или `notFound()`.

**Метод 3:** `findAll(ServerRequest request)` → `Mono<ServerResponse>`
**Логика:** Извлечь `page` и `size` из query params → `service.findAll(PageRequest.of(page, size))` → `collectList()` → `ServerResponse.ok()`.

**Метод 4:** `update(ServerRequest request)` → `Mono<ServerResponse>`
**Логика:** Извлечь `id` из path → `request.bodyToMono(AutoPaymentUpdateRequest.class)` → `flatMap(service::update)` → `ServerResponse.ok()`.

**Метод 5:** `delete(ServerRequest request)` → `Mono<ServerResponse>`
**Логика:** Извлечь `id` из path → `service.delete(id)` → `ServerResponse.noContent()`.

**Метод 6:** `updateStatus(ServerRequest request)` → `Mono<ServerResponse>`
**Логика:** Извлечь `id` из path → `request.bodyToMono(StatusUpdateRequest.class)` → `flatMap(service::updateStatus)` → `ServerResponse.ok()`.

> **Задание:** Создать `AutoPaymentHandler` с 6 методами для CRUD операций.

---

### 3.4. ReactiveService

**Таз на `ReactiveService`:**

**Класс:** `ReactiveService`
**Пакет:** `com.auto_payments.reactive`

**Метод:** `findAll()` → `Flux<AutoPayment>`
**Возвращает:** `Flux<AutoPayment>` — все автоплатежи

**Метод:** `findById(String id)` → `Mono<AutoPayment>`
**Принимает:** `String id`
**Возвращает:** `Mono<AutoPayment>` — один автоплатёж

**Метод:** `findByStatus(AutoPaymentStatus status)` → `Flux<AutoPayment>`
**Принимает:** `AutoPaymentStatus`
**Возвращает:** `Flux<AutoPayment>` — платежи по статусу

> **Задание:** Создать reactive service layer с Mono/Flux методами.

### 3.4. WebFlux vs Spring MVC

| Feature            | Spring MVC (Servlet)     | Spring WebFlux (Reactive)    |
|--------------------|--------------------------|------------------------------|
| Thread model       | Blocking (one per req)   | Non-blocking (event loop)    |
| Container          | Tomcat, Jetty            | Netty (default)              |
| API                | @RestController          | @Controller + RouterFunction |
| DB access          | Blocking JDBC            | R2DBC / Reactive JDBC        |
| Throughput         | Moderate                 | High (10x+)                  |
| Complexity         | Simple                   | Higher (backpressure)        |
| Debugging          | Easy (stack trace)       | Harder (async stack)         |

---

### Теория (roadmap)

- [ ] Backpressure handling
- [ ] Schedulers и thread pools в reactive (backpressure практика)

## 4. Backpressure

### 4.1. Что такое backpressure

**Проблема:** Publisher emit faster, чем Subscriber может process.

**Решение:** Subscriber сообщает Publisher, сколько элементов он готов принять.

```
Subscriber: request(10)  →  "Я готов принять 10 элементов"
Publisher:  onNext(item1) →  onNext(item10)  (10 элементов)
Publisher:  request(10)  →  "Больше не надо, подожди"
```

### 4.2. Backpressure Strategies

| Strategy             | Описание                                      |
|----------------------|-----------------------------------------------|
| `onBackpressureBuffer` | Буферизация (может OOM)                     |
| `onBackpressureDrop`   | Drop новых элементов                         |
| `onBackpressureLatest` | Keep latest element                          |
| `onBackpressureError`  | Error when overwhelmed                       |

### 4.3. Flow Control

```java
Flux<AutoPayment> flux = service.findAll()
    .onBackpressureBuffer(1000)       // Buffer up to 1000
    .onBackpressureDrop()             // Or drop excess
    .limitRate(100);                  // Request in batches of 100
```

---

### Теория (roadmap)

- [ ] Native compilation (Spring Boot Native)
- [ ] GraalVM architecture
- [ ] Performance characteristics
- [ ] Use cases для native images

## 5. Native & GraalVM

### 5.1. Native Image

**Идея:** Компилировать Java-приложение в native binary до запуска.

```
Java source → JIT (runtime) → Native code  (traditional)
Java source → AOT (compile) → Native code  (GraalVM)
```

### 5.2. Spring Boot Native

**Зависимости:**

```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-aot</artifactId>
</dependency>
```

**Build:**

```bash
# Maven
./mvnw package -Pnative -Dnative.image.docker.build=true

# Docker
docker build -f Dockerfile.native -t auto-payments-native .
```

### 5.3. Performance Characteristics

| Metric             | JVM (HotSpot)     | GraalVM Native    | Improvement     |
|--------------------|-------------------|-------------------|-----------------|
| Startup time       | 2-5 seconds       | 50-200 ms         | 10-50x faster   |
| Memory usage       | 256-512 MB        | 64-128 MB         | 2-4x less       |
| CPU usage          | Baseline          | Similar           | ~same           |
| Peak throughput    | Baseline          | 10-20% lower      | Slightly lower  |
| Cold start (serverless) | 2-5 seconds  | 50-200 ms         | 10-50x faster   |

### 5.4. Reflection & Native Image Configuration

**Проблема:** GraalVM AOT компиляция не знает о reflection, динамических классах.

**Решение:** `reflect-config.json`:

```json
[
  {
    "name": "com.auto_payments.model.AutoPayment",
    "allDeclaredConstructors": true,
    "allPublicConstructors": true,
    "allDeclaredMethods": true,
    "allPublicMethods": true,
    "allDeclaredFields": true,
    "allPublicFields": true
  }
]
```

**Auto-configuration:** Spring Boot AOT generates native-image configs automatically.

---

### Теория (roadmap)

- [ ] Mixing reactive и imperative code (практика)
- [ ] Reactive Streams (Publisher, Subscriber, Subscription, Processor) (R2DBC)

## 6. Mixing Reactive и Imperative Code

### 6.1. Blocking in Reactive

```java
// BAD: Blocking call in reactive pipeline
Flux<AutoPayment> flux = Flux.fromIterable(ids)
    .map(id -> blockingRepository.findById(id).orElse(null)); // BLOCKS!

// GOOD: Wrap blocking call
Flux<AutoPayment> flux = Flux.fromIterable(ids)
    .map(id -> blockingRepository.findById(id).orElse(null))
    .subscribeOn(Schedulers.boundedElastic());
```

### 6.2. Reactive Repository

**Таз на `AutoPaymentReactiveRepository`:**

**Интерфейс:** `AutoPaymentReactiveRepository`
**Пакет:** `com.auto_payments.r2dbc`
**Расширяет:** `ReactiveCrudRepository<AutoPayment, String>`

**Методы:**

| Метод | Возвращает | Описание |
|-------|-----------|----------|
| `findByStatus(AutoPaymentStatus status)` | `Flux<AutoPayment>` | Найти по статусу |
| `findById(String id)` | `Mono<AutoPayment>` | Найти по ID |
| `findAll()` | `Flux<AutoPayment>` | Все записи |
| `count()` | `Mono<Long>` | Количество записей |

> **Задание:** Создать `ReactiveCrudRepository` с методами findByStatus, findById.

---

### 6.3. R2DBC Configuration

**Таз на `R2DBCConfig`:**

**Класс:** `R2DBCConfig`
**Пакет:** `com.auto_payments.r2dbc`
**Аннотации:** `@Configuration`

**Метод:** `connectionFactory()` → `ConnectionFactory`
**Возвращает:** `ConnectionFactory` для R2DBC PostgreSQL

> **Задание:** Настроить R2DBC connection factory.

**Зависимости в `pom.xml`:**

| Зависимость | Описание |
|-------------|----------|
| `spring-boot-starter-data-r2dbc` | Reactive data access |
| `r2dbc-postgresql` | PostgreSQL driver для R2DBC |

> **Задание:** Добавить R2DBC зависимости в `pom.xml`.

---

### Теория (roadmap)

## 7. Ограничения

| Ограничение            | Значение                                    |
|------------------------|---------------------------------------------|
| Max buffer size        | Настраивается (`onBackpressureBuffer`)      |
| Max parallelism        | N cores (Schedulers.parallel())             |
| Native image memory    | 64-128 MB                                   |
| Native startup         | 50-200 ms                                   |

---

### Теория (roadmap)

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
| 500   | Internal Server Error           |
