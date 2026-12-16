# Ошибки — 01-spec-rest-api-01.md (Ревью 2)

Дата ревью: 2026-12-16
Предыдущее ревью: error-01-spec-rest-api-01.md

---

## ✅ ИСПРАВЛЕНО (из error-01-spec-rest-api-01.md)

1. **Дубликат маппинга** — `getAutoPaymentPage` исправлен на `@GetMapping("/auto-payments")` ✓
2. **`OperationController` — `@RequestParam`** — исправлено на `@PathVariable` ✓ (частично)
3. **`OperationController` — путь** — исправлен на `/api/v1/operations` ✓
4. **Перепутаны HTTP-методы** — `updateAutoPayment` → `@PutMapping`, `updateAutoPaymentStatus` → `@PatchMapping` ✓
5. **`AutoPaymentResponse` — типы дат** — `LocalDate` → `LocalDateTime` ✓
6. **`AutoPaymentResponse` — `@NotBlank` на не-String** — заменено на `@NotNull` ✓
7. **`AutoPaymentUpdateRequest.amount`** — `String` → `BigDecimal` ✓
8. **`AutoPaymentUpdateRequest` — лишнее поле `id`** — удалено ✓
9. **`StatusUpdateRequest` — лишнее поле `id`** — удалено ✓
10. **`OperationResponse` — структура** — `AutoPayment autoPayment` → `UUID autoPaymentId` ✓
11. **`ErrorResponse`** — добавлены поля RFC 7807 ✓

---

## ❌ ОСТАВШИЕСЯ ОШИБКИ

### 1. `AutoPaymentController` — лишний метод с эндпоинтом операций

**Где:** `AutoPaymentController.java` — метод `getAutoPaymentPage` с `@GetMapping("/{UUID}/operations")`

**Что было:** Метод для получения операций автоплатежа находится в `AutoPaymentController`, но по спецификации эндпоинты операций (`GET /api/v1/operations/{id}`) должны быть в `OperationController`.

Также `@RequestParam UUID uuid` — UUID из query-параметра не спарсится автоматически, нужен `@PathVariable`.

**Исправление:** Удалить этот метод из `AutoPaymentController`. Эндпоинт `GET /api/v1/auto-payments/{id}/operations` должен быть в `OperationController` с `@PathVariable UUID id`.

---

### 2. `OperationController` — `@PathVariable String uuid`

**Где:** `OperationController.java` — метод `getOperationById`

**Что было:** `@PathVariable String uuid`

**Исправление:** `@PathVariable UUID uuid` — по спецификации ID операции имеет тип UUID, не String

---

## ИТОГ

Осталось **2 ошибки**. После исправления напишите "проведи ревью повторно".
