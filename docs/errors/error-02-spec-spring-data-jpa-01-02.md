# Ошибки — 02-spec-spring-data-jpa-01.md (Ревью 2)

Дата ревью: 2026-12-16
Предыдущее ревью: error-02-spec-spring-data-jpa-01.md

---

## ✅ ИСПРАВЛЕНО (из error-02-spec-spring-data-jpa-01.md)

1. **`ddl-auto: validate` → `update`** ✓
2. **`Optional<AutoPayment>` → `List<AutoPayment>`** в `AutoPaymentRepository` ✓
3. **`String autoPaymentId` → `UUID autoPaymentId`** в `OperationRepository` ✓
4. **`AutoPaymentRepositoryImpl`** — реализован через Specification ✓
5. **`AutoPaymentFilter`** — добавлены поля, перемещён в `dto/rq/` ✓
6. **`AutoPaymentSpecifications`** — методы реализованы ✓
7. **`executePayment`** — `==` → `!=` ✓
8. **`OperationController`** — `required = false` ✓
9. **`AutoPaymentUpdateStatusMapper`** — убрано `setStatus` ✓

---

## ❌ ОСТАВШИЕСЯ ОШИБКИ

### 1. `AutoPaymentSpecifications` — методы не обрабатывают null-параметры

**Где:** `AutoPaymentSpecifications.java`

**Что было:**
```java
public static Specification<AutoPayment> hasStatus(AutoPaymentStatus status) {
    return (root, query, cb) -> cb.equal(root.get("status"), status);
}
```

**Проблема:** Если `status == null`, `cb.equal(root.get("status"), null)` вернёт `cb.isNull(root.get("status"))` — фильтр по null-значению. Но по спецификации null-параметр должен означать "без фильтра" (пропуск условия).

**Также:**
- `hasAmountBetween(null, null)` → `cb.between(root.get("amount"), null, null)` — **NPE**
- `hasNameContaining(null)` → `cb.like(root.get("name"), "%null%")` — строка "null" в LIKE

**Исправление:**
```java
public static Specification<AutoPayment> hasStatus(AutoPaymentStatus status) {
    if (status == null) return null;
    return (root, query, cb) -> cb.equal(root.get("status"), status);
}

public static Specification<AutoPayment> hasAmountBetween(BigDecimal min, BigDecimal max) {
    return (root, query, cb) -> {
        if (min == null && max == null) return null;
        if (min != null && max != null) return cb.between(root.get("amount"), min, max);
        if (min != null) return cb.greaterThanOrEqualTo(root.get("amount"), min);
        return cb.lessThanOrEqualTo(root.get("amount"), max);
    };
}

public static Specification<AutoPayment> hasNameContaining(String name) {
    if (name == null) return null;
    return (root, query, cb) -> cb.like(root.get("name"), "%" + name + "%");
}
```

---

### 2. `AutoPaymentRepositoryImpl` — не реализованы все фильтры

**Где:** `AutoPaymentRepositoryImpl.java`

**Что было:**
```java
Specification<AutoPayment> spec = Specification
    .where(AutoPaymentSpecifications.hasStatus(filter.status())
        .and(AutoPaymentSpecifications.hasPeriod(filter.period()))
        .and(AutoPaymentSpecifications.hasAmountBetween(filter.amountMin(), filter.amountMax())));
```

**Проблема:** Не обрабатываются `nameContaining` и `hasNextExecutionBefore`. Также `.and(null)` вернёт null-spec, что может сломать цепочку.

**Исправление:**
```java
@Override
public Page<AutoPayment> findByFilters(AutoPaymentFilter filter, Pageable pageable) {
    Specification<AutoPayment> spec = Specification.where(null);

    Specification<AutoPayment> statusSpec = AutoPaymentSpecifications.hasStatus(filter.status());
    if (statusSpec != null) spec = spec.and(statusSpec);

    Specification<AutoPayment> periodSpec = AutoPaymentSpecifications.hasPeriod(filter.period());
    if (periodSpec != null) spec = spec.and(periodSpec);

    Specification<AutoPayment> amountSpec = AutoPaymentSpecifications.hasAmountBetween(filter.amountMin(), filter.amountMax());
    if (amountSpec != null) spec = spec.and(amountSpec);

    Specification<AutoPayment> nameSpec = AutoPaymentSpecifications.hasNameContaining(filter.nameContaining());
    if (nameSpec != null) spec = spec.and(nameSpec);

    Specification<AutoPayment> nextExecSpec = AutoPaymentSpecifications.hasNextExecutionBefore(null);
    // если нужен фильтр по nextExecutionAt

    return autoPaymentRepository.findAll(spec, pageable);
}
```

---

## ИТОГ

Осталось **2 ошибки**. После исправления напишите "проведи ревью повторно".
