# Спецификация REST API — Microservices

## Структура файлов проекта

```
com.auto_payments
├── gateway/
│   ├── GatewayConfig.java             — RouterFunction, Route definitions
│   ├── AuthFilter.java                — JWT validation filter
│   ├── RequestRateLimiter.java        — Rate limiting filter
│   └── CircuitBreakerFilter.java      — Circuit breaker filter
├── discovery/
│   └── ServiceRegistryConfig.java     — Eureka client
├── tracing/
│   ├── TraceContext.java              — Trace/Span IDs
│   └── TracingConfig.java             — Micrometer + Zipkin
├── auth/
│   ├── ServiceAuthConfig.java         — mTLS/JWT service-to-service
│   └── TokenGenerator.java            — JWT generation for services
├── loadbalancer/
│   └── LoadBalancerConfig.java        — Spring Cloud LoadBalancer
├── rate/limiter/
│   ├── RateLimiterConfig.java         — Token bucket algorithm
│   └── KeyResolver.java               — IP/User/Route resolver
├── error/
│   ├── ErrorResponse.java             — RFC 7807 format
│   └── ErrorCodes.java                — ErrorCode enum
├── config/
│   ├── CloudConfig.java               — Spring Cloud Config client
│   └── FeignClientConfig.java         — Service-to-service calls
├── model/
│   ├── AutoPayment.java
│   └── Operation.java
├── repository/
│   ├── AutoPaymentRepository.java
│   └── OperationRepository.java
├── service/
│   ├── AutoPaymentService.java        — @FeignClient for other services
│   └── ContextPropagationService.java — Trace context propagation
├── controller/
│   ├── AutoPaymentController.java
│   └── HealthController.java          — /actuator/health
└── AutoPaymentsApplication.java
```

## 1. Общие сведения

| Параметр         | Значение                                                        |
|------------------|-----------------------------------------------------------------|
| Тема             | Microservices                                                   |
| Подтемы roadmap  | API Gateway, Service discovery, Circuit breaker, Load balancing, Distributed tracing, Configuration management, Service-to-service auth, Context propagation, Rate limiting |
| Уровень          | Senior Java — микросервисная архитектура                        |

---

### Теория (roadmap)

- [ ] API Gateway pattern — зачем нужен, какие проблемы решает (практика)
- [ ] Spring Cloud Gateway — маршрутизация, фильтры, трансформация запросов/ответов

## 2. API Gateway

### 2.1. Spring Cloud Gateway

**Роуты:**

| Route ID             | Path                   | Filter                          | Service ID       |
|----------------------|------------------------|---------------------------------|------------------|
| `auto-payments`      | `/api/v1/auto-payments/**` | Auth filter, Rate limiter    | `auto-payments`  |
| `auth`               | `/api/v1/auth/**`      | No auth filter                  | `auth-service`   |
| `admin`              | `/api/v1/admin/**`     | Admin role filter               | `admin-service`  |
| `operations`         | `/api/v1/operations/**`| Auth filter                     | `auto-payments`  |

### 2.2. Configuration

```yaml
spring:
  cloud:
    gateway:
      routes:
        - id: auto-payments
          uri: lb://auto-payments
          predicates:
            - Path=/api/v1/auto-payments/**
          filters:
            - name: Retry
              args:
                retries: 1
                statuses: SERVICE_UNAVAILABLE
            - name: CircuitBreaker
              args:
                name: autoPaymentsCircuitBreaker
                fallbackUri: forward:/fallback/auto-payments
            - name: RequestRateLimiter
              args:
                redis-rate-limiter.replenishRate: 100
                redis-rate-limiter.burstCapacity: 200
        - id: auth
          uri: lb://auth-service
          predicates:
            - Path=/api/v1/auth/**
        - id: operations
          uri: lb://auto-payments
          predicates:
            - Path=/api/v1/operations/**
```

### 2.3. Filters

| Filter                     | Описание                                      |
|----------------------------|-----------------------------------------------|
| `AuthFilter`               | Валидация JWT token                           |
| `RequestRateLimiter`       | Rate limiting через Redis                     |
| `CircuitBreaker`           | Circuit breaker для downstream services       |
| `Retry`                    | Retry с exponential backoff                   |
| `AddRequestHeader`         | Добавление traceId                            |
| `StripPrefix`              | Удаление префикса из path                     |

---

### Теория (roadmap)

- [ ] Service discovery (Eureka, Consul, K8s)

## 3. Service Discovery

### 3.1. Eureka Server

**Зависимости:**

```xml
<dependency>
    <groupId>org.springframework.cloud</groupId>
    <artifactId>spring-cloud-starter-netflix-eureka-client</artifactId>
</dependency>
```

### 3.2. Service Registration

```yaml
spring:
  cloud:
    discovery:
      enabled: true
eureka:
  client:
    service-url:
      defaultZone: http://localhost:8761/eureka/
    register-with-eureka: true
    fetch-registry: true
  instance:
    prefer-ip-address: true
    instance-id: ${spring.application.name}:${server.port}:${random.uuid}
    lease-renewal-interval-in-seconds: 10
    lease-expiration-duration-in-seconds: 30
```

### 3.3. Services

| Service ID           | URL                              | Port |
|----------------------|----------------------------------|------|
| `eureka-server`      | `http://localhost:8761`         | 8761 |
| `auto-payments`      | `http://localhost:8080`         | 8080 |
| `auth-service`       | `http://localhost:8081`         | 8081 |
| `admin-service`      | `http://localhost:8082`         | 8082 |
| `api-gateway`        | `http://localhost:8083`         | 8083 |

---

### Теория (roadmap)

- [ ] Load balancing (Spring Cloud LoadBalancer, NGINX)

## 4. Load Balancing

### 4.1. Spring Cloud LoadBalancer

**Зависимости:**

```xml
<dependency>
    <groupId>org.springframework.cloud</groupId>
    <artifactId>spring-cloud-starter-loadbalancer</artifactId>
</dependency>
```

### 4.2. Strategies

| Strategy             | Описание                                      |
|----------------------|-----------------------------------------------|
| `RoundRobin`         | По кругу (по умолчанию)                       |
| `Random`             | Случайный выбор                               |
| `Weighted`           | С учётом весов экземпляров                    |
| `ZoneAffinity`       | Приоритет локального zone                     |

---

### Теория (roadmap)

- [ ] Distributed tracing (Zipkin, Jaeger, Micrometer)
- [ ] Context propagation — передача trace ID между сервисами

## 5. Distributed Tracing

### 5.1. Micrometer + Zipkin

**Зависимости:**

```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-actuator</artifactId>
</dependency>
<dependency>
    <groupId>io.micrometer</groupId>
    <artifactId>micrometer-tracing-bridge-brave</artifactId>
</dependency>
<dependency>
    <groupId>io.zipkin.reporter2</groupId>
    <artifactId>zipkin-reporter-brave</artifactId>
</dependency>
```

### 5.2. Trace Context

| Header               | Значение              | Описание                              |
|----------------------|-----------------------|---------------------------------------|
| `X-Trace-Id`         | `trace-001`           | Идентификатор всего trace             |
| `X-Span-Id`          | `span-001`            | Идентификатор текущего span           |
| `X-Parent-Span-Id`   | `span-000`            | Идентификатор родительского span      |
| `X-B3-Sampled`       | `1`                   | 1 = sample, 0 = no sample             |

### 5.3. Trace Example

```
Request → API Gateway (trace-001, span-01)
    ↓
Auto-Payments Service (trace-001, span-02)
    ↓
Database (trace-001, span-03)
```

### 5.4. Configuration

```yaml
management:
  tracing:
    sampling:
      probability: 1.0  # Sample all traces (100%)
  zipkin:
    tracing:
      endpoint: http://localhost:9411/api/v2/spans
```

---

### Теория (roadmap)

- [ ] Service-to-service authentication (mTLS, JWT)

## 6. Service-to-Service Authentication

### 6.1. mTLS

```
Client Service ──(TLS handshake with certificates)──> Target Service
```

| Параметр         | Значение          | Описание                                      |
|------------------|-------------------|-----------------------------------------------|
| `client-cert`    | client.crt        | Сертификат клиента                            |
| `client-key`     | client.key        | Приватный ключ клиента                        |
| `ca-cert`        | ca.crt            | CA сертификат                                 |

### 6.2. JWT for Service-to-Service

```
Service A → Generate JWT (aud: Service B) → Service B → Validate JWT
```

| Claim              | Значение              | Описание                                      |
|--------------------|-----------------------|-----------------------------------------------|
| `sub`              | `service-a`           | Идентификатор сервиса-отправителя             |
| `aud`              | `service-b`           | Идентификатор сервиса-получателя              |
| `exp`              | 300s                  | TTL токена (5 минут)                          |
| `jti`              | UUID                  | Уникальный ID токена                          |

---

### Теория (roadmap)

- [ ] Context propagation — передача trace ID между сервисами (HTTP headers, message headers) (практика)

## 7. Context Propagation

### 7.1. Context Propagation — HTTP Headers

**Таз на `ContextPropagationService`:**

**Класс:** `ContextPropagationService`
**Пакет:** `com.auto_payments.service`
**Аннотация:** `@Service`

**Метод:** `createRestTemplateWithTracing()` → `RestTemplate`
**Возвращает:** `RestTemplate` с interceptor
**Логика:** Создать `RestTemplateBuilder` с `ClientHttpRequestInterceptor`:
1. Извлечь `TraceContext` из `tracing.currentTraceContext()`
2. Если не null → добавить headers `X-Trace-Id` и `X-Span-Id`
3. Выполнить запрос

> **Задание:** Создать `RestTemplate` с interceptor для propagation trace context.

---

### 7.2. Context Propagation — Message Headers

**Таз на propagation для RabbitMQ:**

**Метод:** `sendMessageWithTraceContext(Object payload, String exchange, String routingKey)` → `void`
**Принимает:** `Object payload`, `String exchange`, `String routingKey`
**Логика:** Создать `Message` через `MessageBuilder.withBody(payload).setHeader("X-Trace-Id", traceId).setHeader("X-Span-Id", spanId)`. Отправить через `amqpTemplate.send()`.

> **Задание:** Использовать `MessageBuilder.setHeader()` для propagation trace context в RabbitMQ.

---

### 7.3. TraceContext

**Таз на `TraceContext`:**

**Класс:** `TraceContext`
**Пакет:** `com.auto_payments.tracing`

| Поле | Тип | Описание |
|------|-----|----------|
| `traceId` | `String` | Идентификатор trace |
| `spanId` | `String` | Идентификатор span |
| `parentSpanId` | `String` | Идентификатор родительского span |
| `sampled` | `Boolean` | Флаг семплирования |

> **Задание:** Создать DTO для trace context.

---

### 7.4. TracingConfig

**Таз на `TracingConfig`:**

**Класс:** `TracingConfig`
**Пакет:** `com.auto_payments.tracing`
**Аннотации:** `@Configuration`

**Метод:** `tracing()` → `Tracer`
**Возвращает:** настроенный `Tracer` (Micrometer + Zipkin)

> **Задание:** Создать конфигурацию distributed tracing с Micrometer и Zipkin.

---

### 7.5. ServiceAuthConfig

**Таз на `ServiceAuthConfig`:**

**Класс:** `ServiceAuthConfig`
**Пакет:** `com.auto_payments.auth`
**Аннотации:** `@Configuration`

**Метод:** `serviceJwtDecoder()` → `JwtDecoder`
**Возвращает:** `JwtDecoder` для валидации service-to-service JWT

> **Задание:** Создать конфигурацию service-to-service аутентификации.

---

### 7.6. TokenGenerator

**Таз на `TokenGenerator`:**

**Класс:** `TokenGenerator`
**Пакет:** `com.auto_payments.auth`

**Метод:** `generateServiceToken(String sourceService, String targetService)` → `String`
**Принимает:** `String sourceService`, `String targetService`
**Возвращает:** `String` JWT token
**Claims:**

| Claim | Значение | Описание |
|-------|----------|----------|
| `sub` | `sourceService` | Идентификатор отправителя |
| `aud` | `targetService` | Идентификатор получателя |
| `exp` | now + 300s | TTL 5 минут |
| `jti` | UUID | Уникальный ID |

> **Задание:** Создать `TokenGenerator` для service-to-service JWT.

---

### 7.7. FeignClientConfig

**Таз на `FeignClientConfig`:**

**Класс:** `FeignClientConfig`
**Пакет:** `com.auto_payments.config`
**Аннотации:** `@Configuration`

**Метод:** `requestInterceptor()` → `RequestInterceptor`
**Возвращает:** `RequestInterceptor` для добавления auth header в Feign запросы

> **Задание:** Создать `@FeignClient` конфигурацию с interceptor для propagation.

---

### 7.8. Gateway Filters

**Таз на `AuthFilter`:**

**Класс:** `AuthFilter`
**Пакет:** `com.auto_payments.gateway`

**Метод:** `filter(ServerWebExchange exchange, GatewayFilterChain chain)` → `Mono<Void>`
**Логика:** Извлечь `Authorization` header → валидация JWT → добавить user info в headers → продолжить.

**Таз на `RequestRateLimiter`:**

**Метод:** `filter(ServerWebExchange exchange, GatewayFilterChain chain)` → `Mono<Void>`
**Логика:** Проверить rate limit через Redis → если exceeded → вернуть 429 → иначе продолжить.

**Таз на `CircuitBreakerFilter`:**

**Метод:** `filter(ServerWebExchange exchange, GatewayFilterChain chain)` → `Mono<Void>`
**Логика:** Проверить состояние circuit breaker → если open → вернуть 503 → иначе продолжить.

> **Задание:** Создать gateway filters для auth, rate limiting и circuit breaker.

---

### Теория (roadmap)

- [ ] Rate limiting — token bucket algorithm, Redis-based rate limiting

## 8. Rate Limiting

### 8.1. Token Bucket Algorithm

```
┌─────────────────────────────────────┐
│  Token Bucket                       │
│  ┌─────┐  ┌──────┐  ┌────────────┐ │
│  │ Redis│→│Token  │→│  Consumer   │ │
│  │Store │  │Bucket │  │            │ │
│  └─────┘  └──────┘  └────────────┘ │
│  refill: 100 tokens/sec             │
│  max: 200 tokens                    │
└─────────────────────────────────────┘
```

### 8.2. Configuration

```yaml
spring:
  cloud:
    gateway:
      globalcors:
        corsConfigurations:
          '[/**]':
            allowedOrigins: "*"
            allowedMethods:
              - GET
              - POST
              - PUT
              - PATCH
              - DELETE
      default-filters:
        - name: RequestRateLimiter
          args:
            redis-rate-limiter.replenishRate: 100
            redis-rate-limiter.burstCapacity: 200
            redis-rate-limiter.requestedTokens: 1
            key-resolver: "#{@ipKeyResolver}"
```

### 8.3. Key Resolvers

| Resolver               | Описание                                      |
|------------------------|-----------------------------------------------|
| `@ipKeyResolver`       | По IP адресу                                  |
| `@userKeyResolver`     | По user ID из JWT                             |
| `@routeKeyResolver`    | По route ID                                   |

---

### Теория (roadmap)

- [ ] Error handling в распределённых системах — errorCode, traceId, cause

## 9. Error Handling in Distributed Systems

### 9.1. Error Response Format

```json
{
  "errorCode": "PAYMENT_EXECUTION_FAILED",
  "message": "Payment execution failed due to insufficient funds",
  "traceId": "trace-001",
  "spanId": "span-02",
  "cause": "INSUFFICIENT_FUNDS",
  "timestamp": "2026-12-14T12:00:00Z",
  "details": {
    "paymentId": "550e8400-...",
    "amount": 299.99,
    "currency": "RUB"
  }
}
```

### 9.2. Error Codes

| Code                         | HTTP Status | Описание                              |
|------------------------------|-------------|---------------------------------------|
| `PAYMENT_NOT_FOUND`          | 404         | Автоплатёж не найден                  |
| `PAYMENT_EXECUTION_FAILED`   | 422         | Ошибка выполнения платежа             |
| `SERVICE_UNAVAILABLE`        | 503         | Сервис недоступен                     |
| `RATE_LIMIT_EXCEEDED`        | 429         | Превышен лимит запросов               |
| `AUTHENTICATION_FAILED`      | 401         | Ошибка аутентификации                 |
| `AUTHORIZATION_FAILED`       | 403         | Ошибка авторизации                    |
| `INTERNAL_ERROR`             | 500         | Внутренняя ошибка                     |

---

### Теория (roadmap)

- [ ] Configuration management (Spring Cloud Config, Consul)

## 10. Configuration Management

### 10.1. Spring Cloud Config

```yaml
# Config Server
spring:
  cloud:
    config:
      server:
        git:
          uri: https://github.com/company/auto-payments-config
          search-paths: '{application}'
```

### 10.2. Config per Service

```yaml
# auto-payments.yml (in Config Server)
spring:
  datasource:
    url: jdbc:postgresql://db-host:5432/autopayments
  rabbitmq:
    host: rabbitmq-host
    port: 5672
resilience4j:
  circuitbreaker:
    instances:
      autoPaymentService:
        failure-rate-threshold: 50
```

---

### Теория (roadmap)

- [ ] Rate limiting — token bucket algorithm, Redis-based rate limiting (продолжение)

## 11. Ограничения

| Ограничение            | Значение                                    |
|------------------------|---------------------------------------------|
| Rate limit             | 100 req/sec per IP, 200 burst               |
| Trace sampling         | 100% (production: 10%)                      |
| Service JWT TTL        | 5 minutes                                   |
| Circuit breaker        | 50% failure rate, 30s open                  |

---

### Теория (roadmap)

## 12. HTTP-статусы (сводка)

| Код   | Значение                        |
|-------|---------------------------------|
| 200   | OK                              |
| 201   | Created                         |
| 204   | No Content                      |
| 400   | Bad Request                     |
| 401   | Unauthorized                    |
| 403   | Forbidden                       |
| 404   | Not Found                       |
| 409   | Conflict                        |
| 422   | Unprocessable Entity            |
| 429   | Too Many Requests               |
| 500   | Internal Server Error           |
| 503   | Service Unavailable             |
