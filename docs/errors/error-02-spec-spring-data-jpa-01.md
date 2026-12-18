# Ошибки — 02-spec-spring-data-jpa-01.md (Ревью 1)

Дата ревью: 2026-12-16

---

## КРИТИЧЕСКИЕ ОШИБКИ

### 1. `application.yaml` — `ddl-auto: validate` + Flyway без миграций

**Где:** `application.yaml`

**Что было:**
```yaml
spring:
  flyway:
    enabled: true
  jpa:
    hibernate:
      ddl-auto: validate
```

**Почему важно:** Spring Boot запустится и сразу упадёт — нет миграций Flyway и нет таблиц в БД.

**Исправление:**
```yaml
spring:
  jpa:
    hibernate:
      ddl-auto: update  # для разработки
```

---

## ОШИБКИ СООТВЕТСТВИЯ СПЕЦИФИКАЦИИ

### 2. `AutoPaymentRepository` — неправильные типы возвращаемых значений

**Где:** `AutoPaymentRepository.java`

**Что было:**
```java
Optional<AutoPayment> findByStatus(AutoPaymentStatus status);
Optional<AutoPayment> findByStatusAndPeriod(AutoPaymentStatus status, Period period);
Optional<AutoPayment> findByNextExecutionAtBefore(LocalDateTime nextExecutionAt);
Optional<AutoPayment> findByStatusInAndPeriodIn(List<AutoPaymentStatus> statuses, List<Period> periods);
```

**Проблема:** `Optional` для методов, которые могут вернуть несколько записей. Может быть несколько автоплатежей с одинаковым статусом.

**Исправление:**
```java
List<AutoPayment> findByStatus(AutoPaymentStatus status);
List<AutoPayment> findByStatusAndPeriod(AutoPaymentStatus status, Period period);
List<AutoPayment> findByNextExecutionAtBefore(LocalDateTime nextExecutionAt);
List<AutoPayment> findByStatusInAndPeriodIn(List<AutoPaymentStatus> statuses, List<Period> periods);
```

---

### 3. `OperationRepository` — неправильные типы параметров

**Где:** `OperationRepository.java`

**Что было:**
```java
Long countByAutoPaymentId(String autoPaymentId);
BigDecimal sumAmountByAutoPaymentIdAndStatus(@Param("autoPaymentId") String autoPaymentId, ...);
```

**Исправление:**
```java
Long countByAutoPaymentId(UUID autoPaymentId);
BigDecimal sumAmountByAutoPaymentIdAndStatus(@Param("autoPaymentId") UUID autoPaymentId, ...);
```

---

### 4. `AutoPaymentRepositoryImpl` — пустая реализация

**Где:** `AutoPaymentRepositoryImpl.java`

**Что было:** `return null;`

**Исправление:** Реализовать через `Specification`:
```java
@Override
public Page<AutoPayment> findByFilters(AutoPaymentFilter filter, Pageable pageable) {
    Specification<AutoPayment> spec = Specification.where(null);
    if (filter.status() != null) {
        spec = spec.and(AutoPaymentSpecifications.hasStatus(filter.status()));
    }
    // ... остальные фильтры
    return autoPaymentRepository.findAll(spec, pageable);
}
```

---

### 5. `AutoPaymentFilter` — пустой record

**Где:** `AutoPaymentFilter.java`

**Что было:** `public record AutoPaymentFilter() {}`

**Исправление:** Добавить поля:
```java
public record AutoPaymentFilter(
    AutoPaymentStatus status,
    Period period,
    BigDecimal amountMin,
    BigDecimal amountMax,
    String nameContaining
) {}
```

---

### 6. `AutoPaymentSpecifications` — методы не реализованы

**Где:** `AutoPaymentSpecifications.java`

**Что было:** Интерфейс с декларациями методов, но без реализации.

**Исправление:** Реализовать через `Specification<AutoPayment>`:
```java
static Specification<AutoPayment> hasStatus(AutoPaymentStatus status) {
    return (root, query, cb) -> status == null ? null : cb.equal(root.get("status"), status);
}

static Specification<AutoPayment> hasPeriod(Period period) {
    return (root, query, cb) -> period == null ? null : cb.equal(root.get("period"), period);
}
// ... остальные методы
```

---

### 7. `AutoPaymentService.executePayment` — инвертирована логика

**Где:** `AutoPaymentService.java`

**Что было:**
```java
if (autoPayment.getStatus() == AutoPaymentStatus.ACTIVE) {
    throw new InvalidStatusTransitionException("AutoPayment is not active");
}
```

**Проблема:** Исключение выбрасывается когда статус ACTIVE, но нужно наоборот — только ACTIVE должен выполняться.

**Исправление:**
```java
if (autoPayment.getStatus() != AutoPaymentStatus.ACTIVE) {
    throw new InvalidStatusTransitionException("AutoPayment is not active");
}
```

---

### 8. `OperationController.getOperationsPage` — `status` обязателен

**Где:** `OperationController.java`

**Что было:**
```java
@RequestParam AutoPaymentStatus status
```

**Спецификация:** Фильтр по статусу — необязательный параметр.

**Исправление:**
```java
@RequestParam(required = false) AutoPaymentStatus status
```

---

### 9. `AutoPaymentService.updateStatus` — дублирование установки статуса

**Где:** `AutoPaymentService.java`

**Что было:**
```java
autoPayment.transitionStatus(request.status());  // ← устанавливает статус
AutoPayment updatedStatusAutoPayment = autoPaymentRepository.save(
    autoPaymentUpdateStatusMapper.toEntity(request, autoPayment)  // ← тоже устанавливает статус
);
```

**Исправление:** Убрать `autoPayment.transitionStatus(request.status())` — маппер уже устанавливает статус.

---

## ИТОГ

Осталось **9 ошибок**. После исправления напишите "проведи ревью повторно".
