# Ошибки — 01-spec-rest-api-01.md (Ревью 4)

Дата ревью: 2026-12-16
Предыдущее ревью: error-01-spec-rest-api-01-03.md

---

## ✅ ИСПРАВЛЕНО (из error-01-spec-rest-api-01-03.md)

1. **`@PathVariable String uuid` → `UUID uuid`** в `getOperationById` ✓
2. **`@GetMapping("/api/v1/...")` → `@GetMapping("/auto-payments/...")`** ✓
3. **Убран дублирующий `@RequestParam UUID uuid`** ✓

---

## ❌ ОСТАВШИЕСЯ ОШИБКИ

### 1. `OperationController` — `uuid` из пути не извлекается

**Где:** `OperationController.java` — метод `getOperationsPage`

**Что было:**
```java
@GetMapping("/auto-payments/{uuid}/operations")
public PageResponse<OperationResponse> getOperationsPage(
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "20") int size
) {
```

Путь содержит `{uuid}`, но в параметрах метода нет `@PathVariable UUID uuid`. Spring не найдёт параметр для `{uuid}` из пути URL.

**Исправление:** Добавить `@PathVariable UUID uuid`

```java
@GetMapping("/auto-payments/{uuid}/operations")
public PageResponse<OperationResponse> getOperationsPage(
        @PathVariable UUID uuid,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "20") int size
) {
```

**Почему `@PathVariable`, а не `@RequestParam`:**

```
GET /api/v1/auto-payments/550e8400-e29b-41d4-a716-446655440000/operations?page=0&size=20
                                    ^^^^^^^^^^^^^^^^^^^^^^^^^^^^
                                    это {uuid} — часть пути (path variable)
                                                                        ^^^^^^^^^^^^
                                                                        это query-параметры
```

- **`@PathVariable UUID uuid`** — извлекает `uuid` из URL-пути `/auto-payments/{uuid}/operations`
- **`@RequestParam int page`** — извлекает `page` из query-строки `?page=0`

`uuid` нужен для того, чтобы:
1. Spring извлек его из URL-пути
2. Передал в сервис: `operationService.getOperationsByAutoPaymentId(uuid, page, size)`
3. Сервис вызовет репозиторий: `operationRepository.findByAutoPaymentId(uuid, PageRequest.of(page, size))`

`@RequestParam` не подходит — он читает параметры из `?uuid=...` в query-строке, а не из пути URL.

---

## ИТОГ

Осталась **1 ошибка**. После исправления напишите "проведи ревью повторно".
