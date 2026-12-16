# Ошибки — 01-spec-rest-api-01.md (Ревью 3)

Дата ревью: 2026-12-16
Предыдущее ревью: error-01-spec-rest-api-01-02.md

---

## ✅ ИСПРАВЛЕНО (из error-01-spec-rest-api-01-02.md)

1. **Лишний метод с эндпоинтом операций** — удалён из `AutoPaymentController` ✓
2. **`OperationController` — `@PathVariable`** — перемещён в `OperationController` ✓

---

## ❌ ОСТАВШИЕСЯ ОШИБКИ

### 1. `OperationController` — `@PathVariable String uuid`

**Где:** `OperationController.java` — метод `getOperationById`

**Что было:** `@PathVariable String uuid`

**Исправление:** `@PathVariable UUID uuid` — по спецификации ID операции имеет тип UUID, не String

---

### 2. `OperationController` — неправильный путь `getOperationsPage`

**Где:** `OperationController.java` — метод `getOperationsPage`

**Что было:** `@GetMapping("/api/v1/auto-payments/{uuid}/operations")`

Контроллер уже маппится на `/api/v1`, поэтому полный путь станет `/api/v1/api/v1/auto-payments/{uuid}/operations` — двойной `/api/v1`.

**Исправление:** `@GetMapping("/auto-payments/{uuid}/operations")` — полный путь будет `/api/v1/auto-payments/{uuid}/operations`

---

### 3. `OperationController` — дублирование `uuid` как `@RequestParam` и `@PathVariable`

**Где:** `OperationController.java` — метод `getOperationsPage`

**Что было:**
```java
@GetMapping("/api/v1/auto-payments/{uuid}/operations")
public PageResponse<OperationResponse> getOperationsPage(
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "20") int size,
        @RequestParam UUID uuid  // ← uuid уже в пути как @PathVariable
)
```

**Исправление:** Убрать `@RequestParam UUID uuid` — `uuid` уже объявлен как `@PathVariable UUID uuid`. `@RequestParam` нужен только для `page` и `size`.

---

## ИТОГ

Осталось **3 ошибки**. После исправления напишите "проведи ревью повторно".
