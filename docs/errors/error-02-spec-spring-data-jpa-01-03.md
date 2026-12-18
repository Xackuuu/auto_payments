# Ошибки — 02-spec-spring-data-jpa-01.md (Ревью 3)

Дата ревью: 2026-12-16
Предыдущее ревью: error-02-spec-spring-data-jpa-01-02.md

---

## ✅ ИСПРАВЛЕНО (из error-02-spec-spring-data-jpa-01-02.md)

1. **`hasStatus` — null-проверка добавлена** ✓
2. **`hasAmountBetween` — null-проверки добавлены** ✓
3. **`hasNameContaining` — null-проверка добавлена** ✓

---

## ❌ ОСТАВШИЕСЯ ОШИБКИ

### 1. `hasPeriod` — не обрабатывает null

**Где:** `AutoPaymentSpecifications.java`

**Что было:**
```java
public static Specification<AutoPayment> hasPeriod(Period period) {
    return (root, query, cb) -> cb.equal(root.get("period"), period);
}
```

**Проблема:** Если `period == null`, `cb.equal(root.get("period"), null)` вернёт `isNull` вместо пропуска условия.

**Исправление:**
```java
public static Specification<AutoPayment> hasPeriod(Period period) {
    if (period == null) return null;
    return (root, query, cb) -> cb.equal(root.get("period"), period);
}
```

---

### 2. `hasNextExecutionBefore` — не обрабатывает null

**Где:** `AutoPaymentSpecifications.java`

**Что было:**
```java
public static Specification<AutoPayment> hasNextExecutionBefore(LocalDateTime dateTime) {
    return (root, query, cb) -> cb.lessThan(root.get("nextExecutionAt"), dateTime);
}
```

**Проблема:** Если `dateTime == null`, `cb.lessThan(root.get("nextExecutionAt"), null)` → **NPE**.

**Исправление:**
```java
public static Specification<AutoPayment> hasNextExecutionBefore(LocalDateTime dateTime) {
    if (dateTime == null) return null;
    return (root, query, cb) -> cb.lessThan(root.get("nextExecutionAt"), dateTime);
}
```

---

### 3. `AutoPaymentRepositoryImpl` — `.and(null)` сломает цепочку

**Где:** `AutoPaymentRepositoryImpl.java`

**Что было:**
```java
Specification<AutoPayment> spec = Specification
    .where(AutoPaymentSpecifications.hasStatus(filter.status())
        .and(AutoPaymentSpecifications.hasPeriod(filter.period()))
        .and(AutoPaymentSpecifications.hasAmountBetween(filter.amountMin(), filter.amountMax())))
    .and(AutoPaymentSpecifications.hasNameContaining(filter.nameContaining()));
```

**Проблема:** Если `hasPeriod(filter.period())` вернёт `null` (когда `period == null`), то `spec.and(null)` вернёт `null` и цепочка прервётся.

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
    if (nextExecSpec != null) spec = spec.and(nextExecSpec);

    return autoPaymentRepository.findAll(spec, pageable);
}
```

---

### 4. `hasNextExecutionBefore` не используется в `findByFilters`

**Где:** `AutoPaymentRepositoryImpl.java`

**Проблема:** По спецификации должен быть фильтр по `nextExecutionAt`, но он не используется.

**Исправление:** Добавить в цепочку спецификаций (см. пункт 3).

---

## ИТОГ

Осталось **4 ошибки**. После исправления напишите "проведи ревью повторно".
