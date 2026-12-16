# Спецификация REST API — PostgreSQL Advanced + Database Patterns

## Структура файлов проекта

```
com.auto_payments
├── repository/
│   ├── AutoPaymentRepository.java   — JpaRepository
│   ├── AutoPaymentRepositoryCustom.java — Custom Repository
│   └── AutoPaymentRepositoryImpl.java — Specification Pattern
├── specification/
│   ├── AutoPaymentSpecifications.java — Specification<AutoPayment>
│   └── AutoPaymentFilter.java       — DTO фильтров
├── entitygraph/
│   └── EntityGraphConfig.java       — @EntityGraph конфигурация
├── query/
│   ├── NativeQueryProvider.java     — Native SQL запросы
│   └── QueryOptimizer.java          — Оптимизация запросов
├── cache/
│   ├── CacheConfig.java             —二级 кэш Hibernate
│   └── CacheRegions.java            — Области кэширования
├── datasource/
│   ├── DataSourceConfig.java        — Dual DataSource (read/write)
│   └── DataSourceRouter.java        — Роутинг read/write
├── model/
│   ├── AutoPayment.java
│   └── Operation.java
├── service/
│   ├── AutoPaymentService.java
│   └── OperationService.java
├── controller/
│   ├── AutoPaymentController.java
│   └── OperationController.java
└── AutoPaymentsApplication.java
```

## 1. Общие сведения

### Теория (roadmap)

- [ ] Query optimization и EXPLAIN ANALYZE
- [ ] Specification pattern
- [ ] Repository pattern

| Параметр         | Значение                                                        |
|------------------|-----------------------------------------------------------------|
| Тема             | PostgreSQL Advanced + Database Patterns                         |
| Подтемы roadmap  | EXPLAIN ANALYZE, N+1 problem, @EntityGraph, JOIN FETCH, Connection pooling tuning, Query optimization, Repository pattern, Specification pattern, Unit of Work, Query caching |
| Уровень          | Senior Java — оптимизация запросов и паттерны работы с БД       |

---

## 2. EXPLAIN ANALYZE

### 2.1. Execution Plan

**Цель:** Анализ производительности SQL-запросов, выявление bottleneck.

```sql
EXPLAIN (ANALYZE, BUFFERS, FORMAT JSON)
SELECT ap.* FROM auto_payments ap
WHERE ap.status = 'ACTIVE'
AND ap.period = 'MONTH'
ORDER BY ap.next_execution_at ASC
LIMIT 20 OFFSET 0;
```

### 2.2. Ключевые метрики плана

| Метрика                | Описание                                      | Хорошее значение              |
|------------------------|-----------------------------------------------|-------------------------------|
| `Total runtime`        | Общее время выполнения                        | < 100 мс                      |
| `Seq Scan`             | Последовательное сканирование (плохо)          | Индексы вместо seq scan       |
| `Index Scan`           | Сканирование по индексу (хорошо)              | Предпочтительный метод        |
| `Index Only Scan`      | Сканирование только по индексу (лучше)        | Без доступа к таблице         |
| `Bitmap Heap Scan`     | Bitmap + Heap (хорошо для селективных запросов)| Хороший баланс               |
| `rows`                 | Ожидаемое количество строк                    | Близко к фактическим          |
| `actual rows`          | Фактическое количество строк                  | Близко к expected             |
| `loops`                | Количество повторений                         | 1 (для простых запросов)      |
| `shared hit`           | Страничный кэш (хорошо)                       | Высокое значение               |

### 2.3. Анализ bottleneck

| Признак                  | Причина                                     | Решение                               |
|--------------------------|---------------------------------------------|---------------------------------------|
| `Seq Scan` на большой таблице | Отсутствует индекс                       | Создать индекс                        |
| `actual rows >> expected rows` | Неверная статистика                   | `ANALYZE table`                      |
| `Sort` с `external merge` | Сортировка на диск                          | Увеличить `work_mem`                  |
| `Nested Loop` с большим количеством loops | Плохой join                | `JOIN FETCH` или `@EntityGraph`      |

---

### Теория (roadmap)

- [ ] EXPLAIN ANALYZE — как читать execution plan, анализ bottleneck

## 3. N+1 Problem

### 3.1. Проблема

**Сценарий:** Загрузка AutoPayment с Operation (1 → N).

```java
// BAD: N+1 запрос
List<AutoPayment> payments = repository.findAll();
for (AutoPayment payment : payments) {
    payment.getOperations().size(); // N дополнительных запросов
}
// 1 query for payments + N queries for operations
```

**Execution plan:**
```
Query 1: SELECT * FROM auto_payments;           -- 1 query
Query 2: SELECT * FROM operations WHERE auto_payment_id = ?;  -- N queries
Query 3: SELECT * FROM operations WHERE auto_payment_id = ?;
...
```

### 3.2. Решение 1: @EntityGraph

```java
@EntityGraph(attributePaths = {"operations"})
@Query("SELECT DISTINCT ap FROM AutoPayment ap WHERE ap.status = :status")
List<AutoPayment> findByStatusWithOperations(@Param("status") AutoPaymentStatus status);
```

**Результат:** Один запрос с LEFT JOIN.

### 3.3. Решение 2: @NamedQuery + JOIN FETCH

```java
@Entity
@NamedQueries({
    @NamedQuery(
        name = "AutoPayment.findByStatusWithOperations",
        query = "SELECT DISTINCT ap FROM AutoPayment ap " +
                "LEFT JOIN FETCH ap.operations " +
                "WHERE ap.status = :status"
    )
})
public class AutoPayment { ... }
```

### 3.4. Решение 3: @BatchSize

```java
@OneToMany(mappedBy = "autoPayment", cascade = ALL, orphanRemoval = true)
@BatchSize(size = 25)
private List<Operation> operations;
```

**Результат:** Batch loading — N запросов заменяется на ceil(N/25) запросов.

---

### Теория (roadmap)

- [ ] N+1 problem — почему lazy loading вызывает N+1, как @EntityGraph и JOIN FETCH решают проблему

## 4. @EntityGraph

### 4.1. Типы EntityGraph

| Тип                | Описание                                      |
|--------------------|-----------------------------------------------|
| `FETCH`            | Загружает связанные объекты (как JOIN FETCH)  |
| `SELECT`           | Определяет подзапросы для загрузки             |

### 4.2. Использование

```java
@EntityGraph(type = EntityGraphType.FETCH, attributePaths = {"operations"})
Page<AutoPayment> findByStatus(AutoPaymentStatus status, Pageable pageable);
```

### 4.3. AttributePath

| Path                 | Загружает                                    |
|----------------------|----------------------------------------------|
| `"operations"`       | Операции автоплатежа                         |
| `"operations.autoPayment"` | Автоплатёж операции (для обратной связи) |
| `{"operations", "name"}` | Операции + поле name автоплатежа          |

---

### Теория (roadmap)

- [ ] @EntityGraph — загрузка связанных объектов в одном запросе

## 5. JOIN FETCH

### 5.1. LEFT JOIN FETCH

```java
@Query("SELECT DISTINCT ap FROM AutoPayment ap " +
       "LEFT JOIN FETCH ap.operations " +
       "WHERE ap.status = :status " +
       "ORDER BY ap.createdAt DESC")
List<AutoPayment> findByStatusWithOperations(@Param("status") AutoPaymentStatus status);
```

**SQL:**
```sql
SELECT DISTINCT ap.*, op.*
FROM auto_payments ap
LEFT JOIN operations op ON ap.id = op.auto_payment_id
WHERE ap.status = ?
ORDER BY ap.created_at DESC;
```

### 5.2. Multiple JOIN FETCH

```java
@Query("SELECT DISTINCT ap FROM AutoPayment ap " +
       "LEFT JOIN FETCH ap.operations op " +
       "WHERE ap.status = :status " +
       "AND op.status = :opStatus")
List<AutoPayment> findByStatusAndOperationStatus(
    @Param("status") AutoPaymentStatus status,
    @Param("opStatus") OperationStatus opStatus);
```

---

### Теория (roadmap)

- [ ] JOIN FETCH — LEFT JOIN FETCH для предотвращения N+1

## 6. Connection Pooling (HikariCP)

### 6.1. Настройка HikariCP

```yaml
spring:
  datasource:
    hikari:
      pool-name: AutoPaymentsHikariPool
      maximum-pool-size: 20
      minimum-idle: 5
      idle-timeout: 300000        # 5 минут
      max-lifetime: 1800000       # 30 минут
      connection-timeout: 30000   # 30 секунд
      connection-test-query: SELECT 1
      validation-timeout: 5000
      leak-detection-threshold: 60000  # 60 секунд
```

### 6.2. Tuning параметров

| Параметр                   | Значение          | Описание                                      |
|----------------------------|-------------------|-----------------------------------------------|
| `maximum-pool-size`        | 20                | Максимум подключений                          |
| `minimum-idle`             | 5                 | Минимум idle подключений                      |
| `idle-timeout`             | 300000 мс         | Таймаут idle подключения                      |
| `max-lifetime`             | 1800000 мс        | Максимальное время жизни подключения          |
| `connection-timeout`       | 30000 мс          | Таймаут получения подключения из пула         |
| `leak-detection-threshold` | 60000 мс          | Порог обнаружения утечек                      |

### 6.3. Расчёт pool size

```
pool_size = (CPU_cores * 2) + effective_spindle_count
```

Для PostgreSQL (сетевая БД):
```
pool_size = (CPU_cores * 2) + 1
```

---

### Теория (roadmap)

- [ ] Connection pooling tuning — HikariCP, PgBouncer

## 7. Query Optimization

### 7.1. Индексы

| Index                                    | Query pattern                              | Тип          |
|------------------------------------------|--------------------------------------------|--------------|
| `idx_auto_payment_status`                | WHERE status = ?                           | B-tree       |
| `idx_auto_payment_next_execution`        | WHERE next_execution_at < ?                | B-tree       |
| `idx_auto_payment_period`                | WHERE period = ?                           | B-tree       |
| `idx_auto_payment_status_period`         | WHERE status = ? AND period = ?            | Composite    |
| `idx_operation_auto_payment_id`          | WHERE auto_payment_id = ?                  | B-tree       |
| `idx_operation_status`                   | WHERE status = ?                           | B-tree       |
| `idx_operation_executed_at`              | WHERE executed_at BETWEEN ? AND ?          | B-tree       |

### 7.2. Composite Index

```sql
-- Composite для фильтрации по статусу и периоду
CREATE INDEX idx_auto_payment_status_period ON auto_payments(status, period);

-- Composite для сортировки + фильтрации
CREATE INDEX idx_auto_payment_status_execution ON auto_payments(status, next_execution_at ASC);
```

### 7.3. Covering Index (Index Only Scan)

```sql
CREATE INDEX idx_auto_payment_covering ON auto_payments(status, period, next_execution_at, amount, currency);
```

**Результат:** `Index Only Scan` — без обращения к таблице.

---

### Теория (roadmap)

- [ ] Query optimization — indexes, partitioning, materialized views

## 8. Repository Pattern

### 8.1. Слои репозиториев

```
Controller → Service → Repository (JpaRepository) → RepositoryCustom (Specification)
```

### 8.2. Repository Custom

```java
public interface AutoPaymentRepositoryCustom {
    Page<AutoPayment> findByFilters(AutoPaymentFilter filter, Pageable pageable);
}

public class AutoPaymentRepositoryImpl implements AutoPaymentRepositoryCustom {
    @Override
    public Page<AutoPayment> findByFilters(AutoPaymentFilter filter, Pageable pageable) {
        JpaQueryFactory factory = new JpaQueryFactory(entityManager);
        QAutoPayment q = QAutoPayment.autoPayment;

        BooleanBuilder builder = new BooleanBuilder();
        if (filter.getStatus() != null) {
            builder.and(q.status.eq(filter.getStatus()));
        }
        if (filter.getPeriod() != null) {
            builder.and(q.period.eq(filter.getPeriod()));
        }

        return factory.selectFrom(q)
            .where(builder)
            .offset(pageable.getOffset())
            .limit(pageable.getPageSize())
            .orderBy(getOrderSpecifier(pageable))
            .fetchResults();
    }
}
```

---

### Теория (roadmap)

- [ ] Repository pattern
- [ ] Unit of Work

## 9. Specification Pattern

### 9.1. Specification для фильтрации

```java
public class AutoPaymentSpecifications {
    public static Specification<AutoPayment> hasStatus(AutoPaymentStatus status) {
        return (root, query, cb) -> cb.equal(root.get("status"), status);
    }

    public static Specification<AutoPayment> hasPeriod(Period period) {
        return (root, query, cb) -> cb.equal(root.get("period"), period);
    }

    public static Specification<AutoPayment> hasAmountBetween(BigDecimal min, BigDecimal max) {
        return (root, query, cb) -> cb.between(root.get("amount"), min, max);
    }

    public static Specification<AutoPayment> hasNextExecutionBefore(LocalDateTime dateTime) {
        return (root, query, cb) -> cb.lessThan(root.get("nextExecutionAt"), dateTime);
    }

    public static Specification<AutoPayment> hasNameContaining(String name) {
        return (root, query, cb) -> cb.like(root.get("name"), "%" + name + "%");
    }
}
```

### 9.2. Комбинирование Specifications

```java
Specification<AutoPayment> spec = Specification
    .where(AutoPaymentSpecifications.hasStatus(ACTIVE))
    .and(AutoPaymentSpecifications.hasPeriod(MONTH))
    .and(AutoPaymentSpecifications.hasAmountBetween(BigDecimal.ZERO, new BigDecimal("1000")))
    .and(AutoPaymentSpecifications.hasNextExecutionBefore(LocalDateTime.now().plusDays(7)));

Page<AutoPayment> result = repository.findAll(spec, pageable);
```

---

### Теория (roadmap)

- [ ] Specification pattern

## 10. Unit of Work

### 10.1. JPA Persistence Context как Unit of Work

| Фаза                 | Описание                                      |
|----------------------|-----------------------------------------------|
| Start                | Начало транзакции                              |
| Register             | new AutoPayment() — регистрация в контексте   |
| Flush                | Синхронизация с БД при необходимости          |
| Commit               | Фиксация транзакции                           |
| Rollback             | Откат при ошибке                              |

### 10.2. Flush modes

| Mode             | Когда flushится                              |
|------------------|----------------------------------------------|
| `AUTO`           | Перед SELECT запросами                       |
| `COMMIT`         | Только при commit транзакции                 |
| `MANUAL`         | Только по явному вызову `entityManager.flush()` |

---

### Теория (roadmap)

- [ ] Unit of Work

## 11. Query Caching

### 11.1.二级 кэш Hibernate

```yaml
spring:
  jpa:
    properties:
      hibernate:
        cache:
          use_second_level_cache: true
          use_query_cache: true
          region:
            factory_class: org.hibernate.cache.jcache.JCacheRegionFactory
```

### 11.2. @Cacheable

```java
@Cacheable(value = "autoPayments", key = "#id")
public Optional<AutoPayment> findByIdWithCache(String id) {
    return repository.findById(id);
}
```

### 11.3. Query Cache

```java
@QueryHints(@QueryHint(name = "org.hibernate.cacheable", value = "true"))
@Query("SELECT ap FROM AutoPayment ap WHERE ap.status = :status")
List<AutoPayment> findByStatusCached(@Param("status") AutoPaymentStatus status);
```

---

### Теория (roadmap)

- [ ] Query caching strategies

## 12. Read/Write Separation

### 12.1. Dual DataSource

| DataSource   | Тип       | URL                                    |
|--------------|-----------|----------------------------------------|
| `primary`    | Write     | `jdbc:postgresql://primary:5432/...`   |
| `replica`    | Read      | `jdbc:postgresql://replica:5432/...`   |

### 12.2. @Transactional(readOnly = true)

```java
@Transactional(readOnly = true)
public Page<AutoPayment> findAll(Pageable pageable) {
    return repository.findAll(pageable);
}
```

**Поведение:** Запросы с `readOnly = true` направляются на реплику.

---

## 13. Ограничения

| Ограничение            | Значение                                    |
|------------------------|---------------------------------------------|
| Pool size              | 20 max (настраивается)                      |
| Connection timeout     | 30000 мс                                    |
| Query timeout          | 30000 мс                                    |
| Cache region           | `autoPayments`                              |

---

## 14. Enum-значения

### Period

`MINUTE`, `HOUR`, `WEEK`, `MONTH`, `YEAR`

### AutoPaymentStatus

`ACTIVE`, `PAUSED`, `COMPLETED`, `FAILED`

### OperationStatus

`PENDING`, `SUCCESS`, `FAILED`

---

## 15. HTTP-статусы (сводка)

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
