# Ошибки — 02-spec-spring-data-jpa-01.md (Ревью 4)

Дата ревью: 2026-12-16
Предыдущее ревью: error-02-spec-spring-data-jpa-01-03.md

---

## ✅ ИСПРАВЛЕНО (из error-02-spec-spring-data-jpa-01-03.md)

1. **`hasPeriod` — null-проверка добавлена** ✓
2. **`hasNextExecutionBefore` — null-проверка добавлена** ✓
3. **`AutoPaymentRepositoryImpl` — проверка перед `.and()`** ✓

---

## ❌ ОСТАВШИЕСЯ ОШИБКИ

### 1. `hasAmountBetween` — возврат `null` внутри лямбды (не компилируется)

**Где:** `AutoPaymentSpecifications.java`

**Что было:**
```java
public static Specification<AutoPayment> hasAmountBetween(BigDecimal min, BigDecimal max) {
    return (root, query, cb) -> {
        if (min == null && max == null) return null;  // ← ОШИБКА
        ...
    };
}
```

**Проблема:** Лямбда должна возвращать `Predicate`, а `null` не является `Predicate`. Компилятор ругается.

**Исправление:**
```java
public static Specification<AutoPayment> hasAmountBetween(BigDecimal min, BigDecimal max) {
    return (root, query, cb) -> {
        if (min == null && max == null) return cb.conjunction(); // true — без фильтра
        if (min != null && max != null) return cb.between(root.get("amount"), min, max);
        if (min != null) return cb.greaterThanOrEqualTo(root.get("amount"), min);
        return cb.lessThanOrEqualTo(root.get("amount"), max);
    };
}
```

---

## ИТОГ

Осталась **1 ошибка**. После исправления напишите "проведи ревью повторно".
