# Спецификация REST API — System Design & Communication

## Структура файлов проекта

```
com.auto_payments
├── design/
│   ├── RequirementsCollector.java       — Requirements gathering
│   ├── TradeOffAnalyzer.java           — Trade-off analysis
│   └── CapacityEstimator.java          — Capacity estimation
├── architecture/
│   ├── ArchitectureEvolution.java       — Stage 1 → Stage 6
│   ├── ScalabilityStrategy.java        — Vertical/Horizontal scaling
│   └── DataModelingStrategy.java       — ERD, Index strategy
├── documentation/
│   ├── RFC.java                        — RFC template
│   ├── ADR.java                        — ADR template
│   └── ADRCatalog.java                 — ADR catalog
├── partitioning/
│   ├── TablePartitioner.java           — Table partitioning
│   └── MaterializedViewManager.java    — Materialized views
├── model/
│   ├── AutoPayment.java
│   └── Operation.java
├── repository/
│   ├── AutoPaymentRepository.java
│   └── OperationRepository.java
├── service/
│   ├── AutoPaymentService.java
│   └── OperationService.java
├── controller/
│   ├── AutoPaymentController.java
│   └── DesignController.java           — /api/v1/design/*
├── dto/
│   ├── RequirementsDTO.java            — DTO requirements
│   ├── TradeOffAnalysis.java           — DTO trade-offs
│   └── CapacityEstimation.java         — DTO capacity
└── AutoPaymentsApplication.java
```

## 1. Общие сведения

| Параметр         | Значение                                                        |
|------------------|-----------------------------------------------------------------|
| Тема             | System Design + Communication                                   |
| Подтемы roadmap  | Requirements gathering, Building scalable systems, Trade-off analysis, Data modeling at scale, Technical writing (RFC, ADR) |
| Уровень          | Senior Java — архитектурное проектирование                     |

---

### Теория (roadmap)

- [ ] Requirements gathering (functional и non-functional) (глубоко)

## 2. Requirements Gathering

### 2.1. Functional Requirements

| ID   | Requirement                                     | Priority |
|------|-------------------------------------------------|----------|
| FR-1 | Система должна поддерживать CRUD автоплатежей  | High     |
| FR-2 | Система должна выполнять автоплатежи по расписанию | High  |
| FR-3 | Система должна поддерживать 5 периодов (MINUTE/HOUR/WEEK/MONTH/YEAR) | High |
| FR-4 | Система должна записывать операции выполнения | High     |
| FR-5 | Система должна поддерживать фильтрацию и пагинацию | Medium |
| FR-6 | Система должна поддерживать изменение статуса | Medium   |
| FR-7 | Система должна поддерживать REST API          | High     |
| FR-8 | Система должна аутентифицировать пользователей | High    |
| FR-9 | Система должна кэшировать данные              | Medium   |
| FR-10| Система должна обрабатывать ошибки gracefully | Medium   |

### 2.2. Non-Functional Requirements

| ID   | Requirement                                     | Target           |
|------|-------------------------------------------------|------------------|
| NFR-1| Response time (p95)                             | < 500 ms         |
| NFR-2| Availability                                    | 99.9%            |
| NFR-3| Throughput                                      | ≥ 100 RPS        |
| NFR-4| Error rate                                      | < 0.1%           |
| NFR-5| Data consistency                                | Strong (same DB) |
| NFR-6| Scalability                                     | Horizontal       |
| NFR-7| Security                                        | JWT auth, HTTPS  |
| NFR-8| Test coverage                                   | ≥ 80%            |
| NFR-9| Documentation                                   | OpenAPI + ADR    |
| NFR-10| Monitoring                                    | Actuator + Zipkin |

---

### Теория (roadmap)

- [ ] Building scalable systems from scratch (горячо)
- [ ] Horizontal vs Vertical scaling
- [ ] Load balancing strategies
- [ ] Caching layers (CDN, Redis, application cache)

## 3. Building Scalable Systems

### 3.1. Scalability Strategies

| Strategy           | Описание                                      | Когда использовать                    |
|--------------------|-----------------------------------------------|---------------------------------------|
| `Vertical Scaling` | Увеличить ресурсы одного сервера              | Small projects, quick fix             |
| `Horizontal Scaling` | Добавить больше серверов                    | Production, high traffic              |
| `Caching`          | Кэшировать часто запрашиваемые данные         | Read-heavy workloads                  |
| `Load Balancing`   | Распределить нагрузку между серверами          | Multiple instances                    |
| `Database Scaling` | Read replicas, sharding                       | High read/write volume                |
| `Async Processing` | Асинхронная обработка тяжёлых задач           | Long-running operations               |

### 3.2. Architecture Evolution

```
Stage 1: Monolith (in-memory)
    ↓
Stage 2: Monolith (PostgreSQL)
    ↓
Stage 3: Monolith + Caching (Redis)
    ↓
Stage 4: Monolith + Async (RabbitMQ)
    ↓
Stage 5: Microservices (API Gateway + Eureka)
    ↓
Stage 6: Microservices + Event Sourcing (Kafka)
```

---

### Теория (roadmap)

- [ ] Trade-off analysis
- [ ] Data modeling at scale

## 4. Trade-off Analysis

### 4.1. Database: PostgreSQL vs H2

| Criterion        | PostgreSQL              | H2                      |
|------------------|-------------------------|-------------------------|
| Performance      | High (optimized)        | High (in-memory)        |
| Persistence      | Yes (disk)              | Yes (file/memory)       |
| Concurrency      | Row-level locking       | Limited                 |
| Features         | Full SQL, indexes, views| Basic SQL               |
| Use case         | Production              | Testing/Development     |
| Deployment       | Separate service        | Embedded                |
| **Decision**     | **Production**          | **Testing/Dev**         |

### 4.2. Caching: Caffeine vs Redis

| Criterion        | Caffeine (L1)           | Redis (L2)              |
|------------------|-------------------------|-------------------------|
| Speed            | ~1ns (local)            | ~1ms (network)          |
| Sharing          | No (per-instance)       | Yes (distributed)       |
| Persistence      | No                      | Yes (RDB/AOF)           |
| Complexity       | Low                     | Medium                  |
| Use case         | Hot data, single node   | Distributed cache       |
| **Decision**     | **L1 + L2 together**    |                         |

### 4.3. Sync vs Async Processing

| Criterion        | Synchronous             | Asynchronous            |
|------------------|-------------------------|-------------------------|
| Response time    | Immediate               | Delayed                 |
| Complexity       | Low                     | High                    |
| Reliability      | High (direct)           | Medium (message queue)  |
| Scalability      | Limited                 | High                    |
| Use case         | Simple CRUD             | Payment execution       |
| **Decision**     | **API responses**       | **Payment execution**   |

---

### Теория (roadmap)

- [ ] Data modeling at scale (глубоко)
- [ ] Database scaling (read replicas, sharding)

## 5. Data Modeling at Scale

### 5.1. Entity Relationship

```
┌──────────────────┐       ┌──────────────────┐
│   AutoPayment    │       │    Operation     │
├──────────────────┤       ├──────────────────┤
│ id (UUID, PK)    │1     N│ id (UUID, PK)    │
│ name (String)    │───────│ autoPaymentId    │
│ description      │FK     │ amount (BigDecimal)
│ amount (BigDecimal)│     │ currency (String)│
│ currency (String)│       │ status (Enum)    │
│ period (Enum)    │       │ executedAt       │
│ status (Enum)    │       │ errorMessage     │
│ nextExecutionAt  │       │ createdAt        │
│ createdAt        │       └──────────────────┘
│ updatedAt        │
│ version          │
└──────────────────┘
```

### 5.2. Index Strategy

| Table            | Index                                    | Type        |
|------------------|------------------------------------------|-------------|
| auto_payments    | `idx_status` (status)                    | B-tree      |
| auto_payments    | `idx_next_execution` (next_execution_at) | B-tree      |
| auto_payments    | `idx_status_period` (status, period)     | Composite   |
| operations       | `idx_auto_payment_id` (auto_payment_id)  | B-tree      |
| operations       | `idx_status` (status)                    | B-tree      |
| operations       | `idx_executed_at` (executed_at)          | B-tree      |

---

### Теория (roadmap)

- [ ] Technical writing (RFC, ADR — Architecture Decision Records)
- [ ] Presenting technical solutions

## 6. Technical Writing

### 6.1. RFC (Request for Comments)

**Template:**

```markdown
# RFC: [Title]

## Status
Proposed / Accepted / Rejected / Superseded

## Context
[Описание проблемы и контекста]

## Decision
[Принятое решение]

## Consequences
### Positive
- [Плюсы]
### Negative
- [Минусы]

## Alternatives Considered
1. [Альтернатива 1] — почему не выбрано
2. [Альтернатива 2] — почему не выбрано

## References
- [Ссылки]
```

### 6.2. ADR (Architecture Decision Records)

**Template:**

```markdown
# ADR-001: Use PostgreSQL as Primary Database

## Status
Accepted

## Context
We need a persistent data store for auto-payments and operations.
Requirements: ACID transactions, complex queries, high concurrency.

## Decision
We will use PostgreSQL as the primary database.

## Consequences
### Positive
- ACID compliance
- Rich SQL features (CTEs, window functions)
- Strong ecosystem (Flyway, Hibernate)
- Row-level locking for concurrency

### Negative
- Requires separate service deployment
- Vertical scaling limited
- No native sharding

## References
- PostgreSQL documentation
- Hibernate best practices
```

### 6.3. ADR Catalog

| ADR # | Topic                                    | Status   |
|-------|------------------------------------------|----------|
| 001   | Use PostgreSQL as Primary Database       | Accepted |
| 002   | Use UUID v4 for IDs                      | Accepted |
| 003   | Use Spring Boot 4.2.0                    | Accepted |
| 004   | Use JWT for Authentication               | Accepted |
| 005   | Use Caffeine + Redis for Caching         | Accepted |
| 006   | Use RabbitMQ for Async Processing        | Accepted |
| 007   | Use Resilience4j for Resilience          | Accepted |
| 008   | Use RFC 7807 for Error Responses         | Accepted |
| 009   | Use In-Memory Storage for Stage 1        | Accepted |
| 010   | Use Testcontainers for Integration Tests | Accepted |

---

### Теория (roadmap)

- [ ] Capacity estimation

## 7. Capacity Estimation

### 7.1. Auto-Payments

| Parameter              | Value              |
|------------------------|--------------------|
| Expected payments      | 10,000             |
| Avg operations/payment | 365 (yearly)       |
| Total operations       | 3,650,000          |
| Avg row size           | 256 bytes          |
| Total storage (payments) | 2.5 MB           |
| Total storage (operations) | 912 MB          |

### 7.2. Throughput

| Metric                 | Value              |
|------------------------|--------------------|
| Expected RPS           | 100                |
| Peak RPS               | 500                |
| DB connections (pool)  | 20                 |
| Cache hit rate target  | 80%                |
| Response time (p95)    | < 500 ms           |

---

### Теория (roadmap)

- [ ] Data modeling at scale (patterns: partitioning, materialized views)

## 8. Data Modeling Patterns

### 8.1. Table Partitioning

```sql
-- Partition by month for operations table
CREATE TABLE operations (
    id UUID PRIMARY KEY,
    auto_payment_id UUID NOT NULL,
    amount DECIMAL(12,2) NOT NULL,
    currency VARCHAR(3) NOT NULL,
    status VARCHAR(20) NOT NULL,
    executed_at TIMESTAMP NOT NULL,
    error_message VARCHAR(2000),
    created_at TIMESTAMP NOT NULL
) PARTITION BY RANGE (executed_at);

CREATE TABLE operations_2026_01 PARTITION OF operations
    FOR VALUES FROM ('2026-01-01') TO ('2026-02-01');
CREATE TABLE operations_2026_02 PARTITION OF operations
    FOR VALUES FROM ('2026-02-01') TO ('2026-03-01');
```

### 8.2. Materialized Views

```sql
-- Summary view for dashboard
CREATE MATERIALIZED VIEW auto_payment_summary AS
SELECT
    ap.status,
    ap.period,
    COUNT(*) as payment_count,
    SUM(ap.amount) as total_amount,
    AVG(ap.amount) as avg_amount
FROM auto_payments ap
GROUP BY ap.status, ap.period;

-- Refresh
REFRESH MATERIALIZED VIEW CONCURRENTLY auto_payment_summary;
```

---

### Теория (roadmap)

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
