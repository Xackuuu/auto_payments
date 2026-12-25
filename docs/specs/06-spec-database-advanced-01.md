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

**ТЗ на метод репозитория:**

**Интерфейс:** `AutoPaymentRepository` (расширяет `JpaRepository<AutoPayment, String>`)
**Метод:** `findByStatusWithOperations(AutoPaymentStatus status)` → `List<AutoPayment>`
**Принимает:** `AutoPaymentStatus status`
**Возвращает:** `List<AutoPayment>` с загруженными операциями
**Аннотации:** `@EntityGraph(attributePaths = {"operations"})`, `@Query("SELECT DISTINCT ap FROM AutoPayment ap WHERE ap.status = :status")`
**Логика:** Загружает автоплатежи с операциями в одном запросе (LEFT JOIN). Предотвращает N+1.

> **Задание:** Добавить метод в `AutoPaymentRepository` с `@EntityGraph` и `@Query`.

---

### 3.3. Решение 2: @NamedQuery + JOIN FETCH

**ТЗ на NamedQuery в Entity:**

**Класс:** `AutoPayment`
**Аннотация:** `@NamedQuery` в составе `@NamedQueries`
**Поле:** `name = "AutoPayment.findByStatusWithOperations"`
**Query:** `SELECT DISTINCT ap FROM AutoPayment ap LEFT JOIN FETCH ap.operations WHERE ap.status = :status`

> **Задание:** Добавить `@NamedQuery` в entity `AutoPayment` для загрузки с операциями.

---

### 3.4. Решение 3: @BatchSize

**ТЗ на аннотацию в Entity:**

**Класс:** `AutoPayment`
**Поле:** `operations` (тип `List<Operation>`, `@OneToMany`)
**Аннотация:** `@BatchSize(size = 25)` на поле `operations`
**Логика:** Batch loading — N запросов заменяется на ceil(N/25) запросов.

> **Задание:** Добавить `@BatchSize(size = 25)` на поле `operations` в `AutoPayment`.

---

### 3.5. DTO фильтров

**ТЗ на `AutoPaymentFilter`:**

**Класс:** `AutoPaymentFilter`
**Пакет:** `com.auto_payments.specification`
**Поля:**

| Поле | Тип | Nullable | Описание |
|------|-----|----------|----------|
| `status` | `AutoPaymentStatus` | Да | Фильтр по статусу |
| `period` | `Period` | Да | Фильтр по периодичности |
| `amountMin` | `BigDecimal` | Да | Минимальная сумма |
| `amountMax` | `BigDecimal` | Да | Максимальная сумма |
| `name` | `String` | Да | Поиск по названию |
| `nextExecutionBefore` | `LocalDateTime` | Да | До какого времени следующее выполнение |

> **Задание:** Создать DTO-класс для передачи параметров фильтрации.

---

### 3.6. Native Query Provider

**ТЗ на `NativeQueryProvider`:**

**Класс:** `NativeQueryProvider`
**Пакет:** `com.auto_payments.query`
**Метод:** `findActivePaymentsByPeriod(String period, int page, int size)` → `Page<AutoPayment>`
**Принимает:** `String period`, `int page`, `int size`
**Возвращает:** `Page<AutoPayment>`
**Логика:** Выполняет native SQL запрос с пагинацией для поиска активных платежей по периоду.

> **Задание:** Создать провайдер для native SQL запросов с `@Query(nativeQuery = true)`.

---

### 3.7. Query Optimizer

**ТЗ на `QueryOptimizer`:**

**Класс:** `QueryOptimizer`
**Пакет:** `com.auto_payments.query`
**Метод:** `optimizeQuery(String jpql)` → `String`
**Принимает:** `String jpql` (исходный JPQL запрос)
**Возвращает:** `String` (оптимизированный JPQL запрос)
**Логика:** Добавляет `JOIN FETCH` для предотвращения N+1, добавляет `DISTINCT` при необходимости.

> **Задание:** Создать утилиту для оптимизации JPQL запросов.

---

### Теория (roadmap)

- [ ] N+1 problem — почему lazy loading вызывает N+1, как @EntityGraph и JOIN FETCH решают проблему

## 4. @EntityGraph

### 4.1. Типы EntityGraph

| Тип                | Описание                                      |
|--------------------|-----------------------------------------------|
| `FETCH`            | Загружает связанные объекты (как JOIN FETCH)  |
| `SELECT`           | Определяет подзапросы для загрузки             |

### 4.2. Использование EntityGraph

**ТЗ на методы репозитория с EntityGraph:**

**Интерфейс:** `AutoPaymentRepository`
**Метод 1:** `findByStatus(AutoPaymentStatus status, Pageable pageable)` → `Page<AutoPayment>`
**Аннотация:** `@EntityGraph(type = FETCH, attributePaths = {"operations"})`
**Логика:** Загружает автоплатежи с операциями с пагинацией.

**Метод 2:** `findByIdWithOperations(String id)` → `Optional<AutoPayment>`
**Аннотация:** `@EntityGraph(type = FETCH, attributePaths = {"operations"})`
**Логика:** Загружает один автоплатёж с операциями по ID.

> **Задание:** Добавить методы с `@EntityGraph` в репозиторий.

---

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

**ТЗ на метод репозитория:**

**Метод:** `findByStatusWithOperations(AutoPaymentStatus status)` → `List<AutoPayment>`
**Принимает:** `AutoPaymentStatus status`
**Возвращает:** `List<AutoPayment>` с загруженными операциями
**Аннотация:** `@Query("SELECT DISTINCT ap FROM AutoPayment ap LEFT JOIN FETCH ap.operations WHERE ap.status = :status ORDER BY ap.createdAt DESC")`
**Логика:** JPQL запрос с LEFT JOIN FETCH для загрузки автоплатежей и операций одним запросом.

---

### 5.2. Multiple JOIN FETCH

**ТЗ на метод репозитория:**

**Метод:** `findByStatusAndOperationStatus(AutoPaymentStatus status, OperationStatus opStatus)` → `List<AutoPayment>`
**Принимает:** `AutoPaymentStatus status`, `OperationStatus opStatus`
**Возвращает:** `List<AutoPayment>` с операциями заданного статуса
**Аннотация:** `@Query("SELECT DISTINCT ap FROM AutoPayment ap LEFT JOIN FETCH ap.operations op WHERE ap.status = :status AND op.status = :opStatus")`

> **Задание:** Создать методы репозитория с JOIN FETCH для различных комбинаций фильтров.

---

### 5.3. EntityGraphConfig

**ТЗ на `EntityGraphConfig`:**

**Класс:** `EntityGraphConfig`
**Пакет:** `com.auto_payments.entitygraph`
**Аннотации:** `@Configuration`
**Логика:** Конфигурация EntityGraph для всех репозиториев (опционально, по умолчанию EntityGraph работает без доп. конфигурации).

> **Задание:** Создать конфигурационный класс (если требуется глобальная настройка EntityGraph).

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

**ТЗ на Custom Repository:**

**Интерфейс:** `AutoPaymentRepositoryCustom`
**Пакет:** `com.auto_payments.repository`
**Метод:** `findByFilters(AutoPaymentFilter filter, Pageable pageable)` → `Page<AutoPayment>`
**Принимает:** `AutoPaymentFilter` (DTO фильтров), `Pageable`
**Возвращает:** `Page<AutoPayment>` с результатом фильтрации

**Класс реализации:** `AutoPaymentRepositoryImpl`
**Пакет:** `com.auto_payments.repository`
**Реализует:** `AutoPaymentRepositoryCustom`
**Логика:** Применяет фильтры из `AutoPaymentFilter` к запросу. Если `status != null` — фильтр по статусу. Если `period != null` — фильтр по периоду. Поддерживает пагинацию и сортировку.

> **Задание:** Создать интерфейс `AutoPaymentRepositoryCustom` и реализацию `AutoPaymentRepositoryImpl`. Использовать QueryDSL (`JpaQueryFactory`, `BooleanBuilder`) или JPA `Specification`.

---

### 8.3. Connection Pooling Tuning

**ТЗ на `DataSourceConfig`:**

**Класс:** `DataSourceConfig`
**Пакет:** `com.auto_payments.datasource`
**Аннотации:** `@Configuration`, `@PropertySource` (или использование `application.yml`)
**Метод:** `hikariConfig()` → `HikariConfig`
**Возвращает:** настроенный `HikariConfig` с параметрами пула

**Параметры пула:**

| Параметр | Значение | Описание |
|----------|----------|----------|
| `maximumPoolSize` | 20 | Максимум подключений |
| `minimumIdle` | 5 | Минимум idle подключений |
| `idleTimeout` | 300000 мс | Таймаут idle |
| `maxLifetime` | 1800000 мс | Максимальная жизнь подключения |
| `connectionTimeout` | 30000 мс | Таймаут получения подключения |
| `leakDetectionThreshold` | 60000 мс | Порог обнаружения утечек |

> **Задание:** Настроить HikariCP через `application.yml` или `DataSourceConfig` bean.

---

### Теория (roadmap)

- [ ] Repository pattern
- [ ] Unit of Work

## 9. Specification Pattern

### 9.1. Specification для фильтрации

**ТЗ на класс спецификаций:**

**Класс:** `AutoPaymentSpecifications`
**Пакет:** `com.auto_payments.specification`
**Статические методы (возвращают `Specification<AutoPayment>`):**

| Метод | Принимает | Логика |
|-------|-----------|--------|
| `hasStatus(AutoPaymentStatus status)` | `AutoPaymentStatus` | Фильтр по статусу: `root.get("status").equal(status)` |
| `hasPeriod(Period period)` | `Period` | Фильтр по периодичности: `root.get("period").equal(period)` |
| `hasAmountBetween(BigDecimal min, BigDecimal max)` | `BigDecimal min`, `BigDecimal max` | Фильтр по диапазону сумм: `root.get("amount").between(min, max)` |
| `hasNextExecutionBefore(LocalDateTime dateTime)` | `LocalDateTime` | Фильтр по времени: `root.get("nextExecutionAt").lessThan(dateTime)` |
| `hasNameContaining(String name)` | `String` | Поиск по названию: `root.get("name").like("%" + name + "%")` |

> **Задание:** Создать класс со статическими методами-спецификациями для фильтрации автоплатежей.

---

### 9.2. Комбинирование Specifications

**ТЗ на использование спецификаций:**

**Метод:** `findWithCombinedSpecifications(Specification<AutoPayment> spec, Pageable pageable)` → `Page<AutoPayment>`
**Принимает:** `Specification<AutoPayment>` (комбинированная), `Pageable`
**Возвращает:** `Page<AutoPayment>`
**Логика:** Комбинирует спецификации через `.where().and().and()` и вызывает `repository.findAll(spec, pageable)`.

> **Задание:** В сервисе создать метод, который комбинирует спецификации и вызывает репозиторий.

---

### 9.3. CacheConfig

**ТЗ на `CacheConfig`:**

**Класс:** `CacheConfig`
**Пакет:** `com.auto_payments.cache`
**Аннотации:** `@Configuration`, `@EnableCaching`
**Метод:** `hibernateCacheProperties()` → `Map<String, Object>`
**Возвращает:** карту свойств Hibernate кэша

**Свойства Hibernate кэша:**

| Свойство | Значение | Описание |
|----------|----------|----------|
| `hibernate.cache.use_second_level_cache` | `true` | Включить L2 кэш |
| `hibernate.cache.use_query_cache` | `true` | Включить кэш запросов |
| `hibernate.cache.region.factory_class` | `JCacheRegionFactory` | Фабрика регионов |

> **Задание:** Создать `@EnableCaching` конфигурацию и настроить свойства Hibernate кэша.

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

**ТЗ на кэшируемый метод сервиса:**

**Класс:** `AutoPaymentService`
**Метод:** `findByIdWithCache(String id)` → `Optional<AutoPayment>`
**Принимает:** `String id`
**Возвращает:** `Optional<AutoPayment>`
**Аннотация:** `@Cacheable(value = "autoPayments", key = "#id")`
**Логика:** Проверяет кэш по key `id`. Если нет — вызывает `repository.findById(id)` и сохраняет в кэш.

---

### 11.3. Query Cache

**Таз на кэшируемый запрос репозитория:**

**Интерфейс:** `AutoPaymentRepository`
**Метод:** `findByStatusCached(AutoPaymentStatus status)` → `List<AutoPayment>`
**Принимает:** `AutoPaymentStatus status`
**Возвращает:** `List<AutoPayment>`
**Аннотации:** `@QueryHints(@QueryHint(name = "org.hibernate.cacheable", value = "true"))`, `@Query("SELECT ap FROM AutoPayment ap WHERE ap.status = :status")`

> **Задание:** Добавить `@Cacheable` на метод сервиса и `@QueryHints` на запрос репозитория.

---

### 11.4. CacheEvictService

**Таз на сервис очистки кэша:**

**Класс:** `CacheEvictService`
**Пакет:** `com.auto_payments.cache`
**Аннотация:** `@Service`
**Метод:** `evictAutoPaymentCache(String id)` → `void`
**Принимает:** `String id`
**Аннотация:** `@CacheEvict(value = "autoPayments", key = "#id")`
**Логика:** Удаляет кэш конкретного автоплатежа.

**Метод:** `evictAllAutoPaymentCaches()` → `void`
**Аннотация:** `@CacheEvict(value = "autoPayments", allEntries = true)`
**Логика:** Удаляет все записи кэша автоплатежей.

> **Задание:** Создать сервис для управления очисткой кэша.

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

**ТЗ на методы сервиса с readOnly транзакциями:**

**Класс:** `AutoPaymentService`
**Метод 1:** `findAll(Pageable pageable)` → `Page<AutoPayment>`
**Принимает:** `Pageable`
**Возвращает:** `Page<AutoPayment>`
**Аннотация:** `@Transactional(readOnly = true)`
**Логика:** Чтение всех автоплатежей с пагинацией.

**Метод 2:** `findById(String id)` → `Optional<AutoPayment>`
**Принимает:** `String id`
**Возвращает:** `Optional<AutoPayment>`
**Аннотация:** `@Transactional(readOnly = true)`

> **Задание:** Добавить `@Transactional(readOnly = true)` на все read-методы сервиса.

---

### 12.3. DataSourceRouter

**Таз на роутинг read/write:**

**Класс:** `DataSourceRouter`
**Пакет:** `com.auto_payments.datasource`
**Аннотации:** `@Configuration`
**Метод 1:** `primaryDataSource()` → `DataSource` (write)
**Метод 2:** `replicaDataSource()` → `DataSource` (read)
**Метод 3:** `routingDataSource()` → `RoutingDataSource`
**Возвращает:** `RoutingDataSource` с определением `determineCurrentLookupKey()`

**Свойства:**

| DataSource | Тип | URL | Описание |
|------------|-----|-----|----------|
| `primary` | Write | `jdbc:postgresql://primary:5432/...` | Основной источник (записи) |
| `replica` | Read | `jdbc:postgresql://replica:5432/...` | Реплика (чтение) |

> **Задание:** Создать `RoutingDataSource` с переключением между primary и replica на основе `@Transactional(readOnly = true)`.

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
