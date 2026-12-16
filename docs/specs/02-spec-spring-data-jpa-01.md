# Спецификация REST API — Spring Data JPA / Hibernate

## Структура файлов проекта

```
com.auto_payments
├── model/
│   ├── AutoPayment.java             — @Entity, @Table, @Id, @GeneratedValue
│   ├── Operation.java               — @Entity, @ManyToOne, @OneToMany
│   ├── Period.java                  — Enum
│   ├── AutoPaymentStatus.java       — Enum
│   └── OperationStatus.java         — Enum
├── repository/
│   ├── AutoPaymentRepository.java   — JpaRepository, JpaSpecificationExecutor
│   ├── OperationRepository.java     — JpaRepository
│   └── AutoPaymentRepositoryCustom.java — Custom Repository interface
├── repository/
│   └── AutoPaymentRepositoryImpl.java — Specification Pattern
├── specification/
│   ├── AutoPaymentSpecifications.java — Specification<AutoPayment>
│   └── AutoPaymentFilter.java       — DTO фильтров
├── service/
│   ├── AutoPaymentService.java      — @Service, @Transactional
│   └── OperationService.java        — @Service
├── controller/
│   ├── AutoPaymentController.java   — @RestController
│   └── OperationController.java     — @RestController
├── exception/
│   ├── AutoPaymentExceptionHandler.java — @ControllerAdvice
│   ├── ResourceNotFoundException.java
│   ├── ConflictException.java
│   └── OptimisticLockException
├── dto/
│   ├── AutoPaymentCreateRequest.java
│   ├── AutoPaymentUpdateRequest.java
│   ├── AutoPaymentResponse.java
│   └── ErrorResponse.java
└── AutoPaymentsApplication.java
```

## 1. Общие сведения

### Теория (roadmap)

- [ ] @Entity, @Table, @Id, @GeneratedValue
- [ ] @Transactional management: @Transactional (propagation, isolation, rollbackFor)

| Параметр         | Значение                                                        |
|------------------|-----------------------------------------------------------------|
| Тема             | Spring Data JPA / Hibernate                                     |
| Подтемы roadmap  | @Entity, @Table, @Id, @GeneratedValue, @OneToMany/@ManyToOne, Fetch types EAGER/LAZY, @Transactional, Pagination, @Query, Dirty checking, Optimistic locking @Version, JPA lifecycle, Cascade types |
| Уровень          | Senior Java — глубокое понимание JPA/Hibernate                  |

---

## 2. JPA-сущности

### 2.1. AutoPayment

```
@Entity
@Table(name = "auto_payments", indexes = {
    @Index(name = "idx_auto_payment_status", columnList = "status"),
    @Index(name = "idx_auto_payment_next_execution", columnList = "next_execution_at"),
    @Index(name = "idx_auto_payment_period", columnList = "period")
})
```

| Поле               | Аннотация                       | Тип              | Ограничения                                       | Nullable |
|--------------------|---------------------------------|------------------|---------------------------------------------------|----------|
| `id`               | `@Id` + `@GeneratedValue`       | `String (UUID)`  | UUID v4, генерируется сервером                    | Нет      |
| `name`             | `@Column(length = 255)`         | `String`         | @NotBlank, @Size(1, 255)                          | Нет      |
| `description`      | `@Column(length = 1000)`        | `String`         | @Size(max = 1000)                                 | Да       |
| `amount`           | `@Column(precision = 12, scale = 2)` | `BigDecimal` | @NotNull, @DecimalMin("0.01")                     | Нет      |
| `currency`         | `@Column(length = 3)`           | `String`         | @NotBlank, @Pattern("^[A-Z]{3}$")                 | Нет      |
| `period`                     | `@Enumerated(EnumType.STRING)`  | `Period`         | `DAY`, `WEEK`, `MONTH`, `YEAR`, `CUSTOM`          | Нет      |
| `customIntervalSeconds`      | `@Column`                       | `Long`           | Для `CUSTOM` > 0                                  | Да       |
| `status`           | `@Enumerated(EnumType.STRING)`  | `AutoPaymentStatus` | ACTIVE/PAUSED/COMPLETED/FAILED                  | Нет      |
| `lastExecutedAt`   | `@Column`                       | `LocalDateTime`  | —                                                 | Да       |
| `nextExecutionAt`  | `@Column`                       | `LocalDateTime`  | —                                                 | Да       |
| `createdAt`        | `@Column`                       | `LocalDateTime`  | —                                                 | Нет      |
| `updatedAt`        | `@Column`                       | `LocalDateTime`  | —                                                 | Нет      |
| `version`          | `@Version`                      | `Integer`        | Optimistic locking                                | Нет      |

**Listeners:**

```java
@EntityListeners(AuditingEntityListener.class)
```

### 2.2. Operation

```
@Entity
@Table(name = "operations", indexes = {
    @Index(name = "idx_operation_auto_payment_id", columnList = "auto_payment_id"),
    @Index(name = "idx_operation_status", columnList = "status"),
    @Index(name = "idx_operation_executed_at", columnList = "executed_at")
})
```

| Поле               | Аннотация                       | Тип              | Ограничения                                       | Nullable |
|--------------------|---------------------------------|------------------|---------------------------------------------------|----------|
| `id`               | `@Id` + `@GeneratedValue`       | `String (UUID)`  | UUID v4                                           | Нет      |
| `autoPayment`      | `@ManyToOne(fetch = LAZY)`      | `AutoPayment`    | Не null, связь с автоплатежем                    | Нет      |
| `autoPaymentId`    | `@JoinColumn(name = "auto_payment_id")` | `String`  | FK → auto_payments.id                             | Нет      |
| `amount`           | `@Column(precision = 12, scale = 2)` | `BigDecimal` | @NotNull                                          | Нет      |
| `currency`         | `@Column(length = 3)`           | `String`         | @NotBlank                                         | Нет      |
| `status`           | `@Enumerated(EnumType.STRING)`  | `OperationStatus` | PENDING/SUCCESS/FAILED                            | Нет      |
| `executedAt`       | `@Column`                       | `LocalDateTime`  | —                                                 | Нет      |
| `errorMessage`     | `@Column(length = 2000)`        | `String`         | —                                                 | Да       |
| `createdAt`        | `@Column`                       | `LocalDateTime`  | —                                                 | Нет      |

### 2.3. Связь @ManyToOne / @OneToMany

```
AutoPayment 1 ──── * N  Operation
```

| Направление    | Аннотация                    | Fetch   | Cascade           | Описание                      |
|----------------|------------------------------|---------|--------------------|-------------------------------|
| AutoPayment → Operation | `@OneToMany(mappedBy = "autoPayment", cascade = ALL, orphanRemoval = true)` | LAZY | ALL, orphanRemoval | Операции автоплатежа         |
| Operation → AutoPayment | `@ManyToOne(fetch = LAZY)` | LAZY | NONE               | Автоплатёж операции          |

> **Fetch Type:** `LAZY` по умолчанию. `EAGER` не используется для `@OneToMany` (риск N+1).

---

### Теория (roadmap)

- [ ] @Entity, @Table, @Id, @GeneratedValue (практика)
- [ ] @OneToMany, @ManyToOne, @OneToOne, @ManyToMany
- [ ] Cascade types и orphanRemoval
- [ ] Fetch types: EAGER vs LAZY

## 3. Репозитории (Spring Data JPA)

### 3.1. AutoPaymentRepository

```java
public interface AutoPaymentRepository extends JpaRepository<AutoPayment, String>,
        JpaSpecificationExecutor<AutoPayment>,
        AutoPaymentRepositoryCustom {
```

**Методы JpaRepository:**

| Метод                      | Описание                              |
|----------------------------|---------------------------------------|
| `save(AutoPayment)`        | Сохранить (insert или update)         |
| `findById(String)`         | Найти по ID (Optional)                |
| `findAll()`                 | Все записи                            |
| `findAll(Pageable)`        | Пагинация                             |
| `deleteById(String)`       | Удалить по ID                         |
| `count()`                   | Количество записей                    |
| `existsById(String)`       | Проверка существования                |

**Кастомные методы:**

| Метод                      | Описание                              |
|----------------------------|---------------------------------------|
| `findByStatus(AutoPaymentStatus)` | Фильтр по статусу             |
| `findByStatusAndPeriod(AutoPaymentStatus, Period)` | Фильтр по статусу и периоду |
| `findByNextExecutionAtBefore(LocalDateTime)` | Активные платежи с upcoming execution |
| `findByStatusInAndPeriodIn(List<AutoPaymentStatus>, List<Period>)` | Множественный фильтр |

**@Query методы:**

```java
@Query("SELECT ap FROM AutoPayment ap WHERE ap.status = :status " +
       "AND (:period IS NULL OR ap.period = :period) " +
       "ORDER BY :sortField :sortDirection")
List<AutoPayment> findFiltered(@Param("status") AutoPaymentStatus status,
                               @Param("period") Period period,
                               @Param("sortField") String sortField,
                               @Param("sortDirection") String sortDirection,
                               Pageable pageable);
```

### 3.2. OperationRepository

```java
public interface OperationRepository extends JpaRepository<Operation, String>,
        JpaSpecificationExecutor<Operation> {
```

**Методы:**

| Метод                              | Описание                              |
|------------------------------------|---------------------------------------|
| `findByAutoPaymentId(String)`      | Операции автоплатежа                  |
| `findByAutoPaymentIdAndStatus(String, OperationStatus)` | Фильтр по статусу |
| `findByAutoPaymentId(Pageable, String)` | Пагинация операций автоплатежа |
| `countByAutoPaymentId(String)`     | Количество операций                   |
| `sumAmountByAutoPaymentIdAndStatus(String, OperationStatus)` | Сумма операций |

### 3.3. Custom Repository (Specification Pattern)

```java
public interface AutoPaymentRepositoryCustom {
    Page<AutoPayment> findByFilters(AutoPaymentFilter filter, Pageable pageable);
}
```

**AutoPaymentSpecification:**

| Specification                | Условие                                   |
|------------------------------|-------------------------------------------|
| `hasStatus(AutoPaymentStatus)` | Фильтр по статусу                       |
| `hasPeriod(Period)`           | Фильтр по периодичности                   |
| `hasAmountBetween(BigDecimal, BigDecimal)` | Диапазон сумм               |
| `hasNameContaining(String)`   | Поиск по названию (LIKE)                  |
| `hasNextExecutionBefore(LocalDateTime)` | Upcoming execution                  |

---

### Теория (roadmap)

- [ ] Spring Data JPA repositories: custom queries, @Query
- [ ] Pagination и Specification API
- [ ] N+1 problem и способы решения (@EntityGraph, JOIN FETCH)

## 4. JPA Lifecycle

### 4.1. Состояния сущности

```
NEW (new AutoPayment())
    ↓ persist()
MANAGED (attached to Persistence Context)
    ↓ flush()
    ↓
    ├── DETACHED (entityManager.clear() / detach())
    └── REMOVED (delete())
```

| Состояние   | Описание                                          |
|-------------|---------------------------------------------------|
| `NEW`       | Объект создан, но не сохранён в БД                |
| `MANAGED`   | Объект связан с Persistence Context, изменения синхронизируются |
| `DETACHED`  | Объект не связан с Persistence Context            |
| `REMOVED`   | Объект помечен на удаление                        |

### 4.2. Entity Listeners / Callbacks

| Callback               | Когда вызывается                          |
|------------------------|-------------------------------------------|
| `@PrePersist`         | Перед INSERT                              |
| `@PostPersist`        | После INSERT                              |
| `@PreUpdate`          | Перед UPDATE                              |
| `@PostUpdate`         | После UPDATE                              |
| `@PreRemove`          | Перед DELETE                              |
| `@PostRemove`         | После DELETE                              |
| `@PreLoad`            | Перед загрузкой из БД                     |

**Пример:**

```java
@PrePersist
void onCreate() {
    this.createdAt = LocalDateTime.now();
    this.updatedAt = LocalDateTime.now();
    this.status = AutoPaymentStatus.ACTIVE;
}

@PreUpdate
void onUpdate() {
    this.updatedAt = LocalDateTime.now();
}
```

---

### Теория (roadmap)

- [ ] JPA lifecycle entities: new, managed, detached, removed
- [ ] Entity listeners и callbacks

## 5. Dirty Checking и Flush

### 5.1. Dirty Checking

**Механизм:** Hibernate автоматически отслеживает изменения managed-сущностей и синхронизирует с БД при flush.

| Ситуация                         | Flush автоматически |
|----------------------------------|---------------------|
| Вызов `findById()`               | Да                  |
| Вызов `findAll()`                | Да                  |
| Вызов `count()`                  | Да                  |
| Вызов `delete()`                 | Да                  |
| Транзакция commit                | Да                  |
| Явный `entityManager.flush()`    | Да                  |

### 5.2. Flush Mode

| Mode             | Поведение                                     |
|------------------|-----------------------------------------------|
| `AUTO` (default) | Flush перед запросами SELECT                  |
| `COMMIT`         | Flush только при commit транзакции            |
| `MANUAL`         | Только явный `flush()`                        |

---

### Теория (roadmap)

- [ ] Dirty checking и flush

## 6. @Transactional

### 6.1. Атрибуты @Transactional

| Атрибут              | Значение по умолчанию | Описание                                      |
|----------------------|-----------------------|-----------------------------------------------|
| `propagation`        | `REQUIRED`            | Тип распространения транзакции                |
| `isolation`          | `DEFAULT`             | Уровень изоляции (из БД)                      |
| `readOnly`           | `false`               | Read-only режим (оптимизация для SELECT)      |
| `timeout`            | —                     | Таймаут транзакции в секундах                 |
| `rollbackFor`        | `RuntimeException`    | Исключения, вызывающие rollback               |
| `noRollbackFor`      | `Exception`           | Исключения, НЕ вызывающие rollback            |

### 6.2. Propagation

| Propagation          | Поведение                                     |
|----------------------|-----------------------------------------------|
| `REQUIRED`           | Использовать существующую или создать новую   |
| `REQUIRES_NEW`       | Всегда создавать новую (suspend текущую)      |
| `SUPPORTS`           | Использовать существующую, если есть          |
| `NOT_SUPPORTED`      | Выполнять без транзакции                      |
| `MANDATORY`          | Только существующая транзакция                 |
| `NEVER`              | Только без транзакции                         |
| `NESTED`             | Вложенная транзакция (savepoint)              |

### 6.3. Service методы и транзакции

| Сервис                 | Метод              | @Transactional | readOnly | Propagation |
|------------------------|--------------------|----------------|----------|-------------|
| `AutoPaymentService`   | `create()`         | Да             | Нет      | REQUIRED    |
| `AutoPaymentService`   | `update()`         | Да             | Нет      | REQUIRED    |
| `AutoPaymentService`   | `delete()`         | Да             | Нет      | REQUIRED    |
| `AutoPaymentService`   | `findById()`       | Да             | Да       | REQUIRED    |
| `AutoPaymentService`   | `findAll()`        | Да             | Да       | REQUIRED    |
| `AutoPaymentService`   | `executePayment()` | Да             | Нет      | REQUIRES_NEW |

---

### Теория (roadmap)

- [ ] @Transactional management: @Transactional (propagation, isolation, rollbackFor)

## 7. Optimistic Locking (@Version)

### 7.1. Механизм

```java
@Version
private Integer version;
```

**Поведение:**

| Ситуация                         | Результат                           |
|----------------------------------|-------------------------------------|
| Два пользователя читают одну запись | Оба получают version = 1        |
| Первый обновляет: version → 2    | Успешно                             |
| Второй обновляет: version = 1    | `OptimisticLockException`           |

### 7.2. Обработка OptimisticLockException

| Код | Условие                                |
|-----|----------------------------------------|
| 409 | Conflict — запись изменена другим пользователем |

---

### Теория (roadmap)

- [ ] Optimistic locking (@Version) vs Pessimistic locking

## 8. Pagination и Specification API

### 8.1. Pagination

| Параметр         | Значение по умолчанию | Описание                              |
|------------------|-----------------------|---------------------------------------|
| `page`           | 0                     | Номер страницы (0-based)              |
| `size`           | 20                    | Размер страницы                       |
| `sort`           | `createdAt:DESC`      | Сортировка                            |

**Response:**

```json
{
  "content": [...],
  "page": {
    "number": 0,
    "size": 20,
    "totalElements": 150,
    "totalPages": 8,
    "last": false,
    "first": true,
    "numberOfElements": 20
  }
}
```

### 8.2. Specification API

```java
Specification<AutoPayment> spec = Specification
    .where(AutoPaymentSpecifications.hasStatus(AutoPaymentStatus.ACTIVE))
    .and(AutoPaymentSpecifications.hasPeriod(Period.MONTH))
    .and(AutoPaymentSpecifications.hasAmountBetween(min, max));

Page<AutoPayment> result = repository.findAll(spec, pageable);
```

---

### Теория (roadmap)

- [ ] Pagination и Specification API

## 9. Cascade types и orphanRemoval

### 9.1. Cascade types

| Type               | Поведение                                     |
|--------------------|-----------------------------------------------|
| `PERSIST`          | persist() вызывает persist() на связанную     |
| `MERGE`            | merge() вызывает merge() на связанную         |
| `REMOVE`           | delete() вызывает delete() на связанную       |
| `REFRESH`          | refresh() вызывает refresh() на связанную     |
| `DETACH`           | detach() вызывает detach() на связанную       |
| `ALL`              | Все вышеперечисленные                         |

### 9.2. orphanRemoval

```java
@OneToMany(mappedBy = "autoPayment", cascade = ALL, orphanRemoval = true)
```

**Поведение:** При удалении Operation из коллекции AutoPayment.operations — запись автоматически удаляется из БД.

---

### Теория (roadmap)

- [ ] Cascade types и orphanRemoval

## 10. Fetch types: EAGER vs LAZY

### 10.1. Рекомендации

| Связь                  | Fetch Type | Обоснование                           |
|------------------------|------------|---------------------------------------|
| `@ManyToOne`           | `LAZY`     | Редко нужны данные родителя при загрузке |
| `@OneToOne`            | `LAZY`     | Зависит от использования              |
| `@OneToMany`           | `LAZY`     | **Всегда LAZY** (риск N+1 при EAGER) |
| `@ManyToMany`          | `LAZY`     | Риск N+1 при EAGER                    |

### 10.2. Решение N+1

| Метод                    | Описание                                      |
|--------------------------|-----------------------------------------------|
| `@EntityGraph`           | Загрузка связанных объектов в одном запросе   |
| `@NamedQuery` + `JOIN FETCH` | Кастомный запрос с JOIN                   |
| `@BatchSize`             | Batch loading для связанных сущностей         |

---

## 11. Типы генерации ID

| Generator              | Описание                                      |
|------------------------|-----------------------------------------------|
| `UUID` (custom)        | UUID v4, генерируется в Java до persist()     |
| `GenerationType.UUID`  | Генерация на уровне БД (PostgreSQL gen_random_uuid()) |
| `GenerationType.IDENTITY` | Auto-increment (SERIAL)                    |
| `GenerationType.SEQUENCE` | Sequence (PostgreSQL sequence)              |

**Рекомендуемый:** UUID v4 в Java — не зависит от БД, предсказуемый ID.

---

### Теория (roadmap)

- [ ] Fetch types: EAGER vs LAZY

## 12. Ограничения

| Ограничение            | Значение                                    |
|------------------------|---------------------------------------------|
| Минимальная сумма      | 0.01                                        |
| Максимальная точность  | 12 цифр, 2 знака после запятой              |
| Optimistic locking     | @Version для предотвращения конфликтов      |

---

## 13. Enum-значения

### Period

`DAY`, `WEEK`, `MONTH`, `YEAR`, `CUSTOM`

### AutoPaymentStatus

`ACTIVE`, `PAUSED`, `COMPLETED`, `FAILED`

### OperationStatus

`PENDING`, `SUCCESS`, `FAILED`

---

## 14. HTTP-статусы (сводка)

| Код   | Значение                        |
|-------|---------------------------------|
| 200   | OK                              |
| 201   | Created                         |
| 204   | No Content                      |
| 400   | Bad Request                     |
| 404   | Not Found                       |
| 409   | Conflict (OptimisticLockException) |
| 422   | Unprocessable Entity            |
| 500   | Internal Server Error           |
