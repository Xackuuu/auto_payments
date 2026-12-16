# Ошибки — 01-spec-rest-api-01.md

Дата ревью: 2026-12-16

---

## КРИТИЧЕСКИЕ ОШИБКИ

### 1. Дубликат `@GetMapping("/auto-payments/{uuid}")` в `AutoPaymentController`

**Где:** `AutoPaymentController.java` — метод `getAutoPaymentPage`

**Что было:** Два метода с одинаковым маппингом `@GetMapping("/auto-payments/{uuid}")` и `@GetMapping("/auto-payments/{id}")`. Spring не может запуститься — не определит, какой метод вызывать.

**Исправление:** `getAutoPaymentPage` должен иметь `@GetMapping("/auto-payments")` без параметров пути.

---

### 2. `OperationController` — `@RequestParam` вместо `@PathVariable`

**Где:** `OperationController.java` — методы `getOperationById` и `getAutoPaymentPage`

**Что было:**
- `getOperationById` использует `@RequestParam String uuid`
- `getAutoPaymentPage` (в `AutoPaymentController`) использует `@RequestParam UUID uuid`

**Исправление:** Оба должны использовать `@PathVariable UUID uuid`

---

### 3. `OperationController` — неправильный путь

**Где:** `OperationController.java`

**Что было:** Контроллер маппится на `/api/v1/auto-payments`, но эндпоинт `GET /api/v1/operations/{id}` должен быть на уровне `/api/v1/operations`

**Исправление:** `@RequestMapping("/api/v1/operations")`

---

## ОШИБКИ СООТВЕТСТВИЯ СПЕЦИФИКАЦИИ

### 4. Перепутаны HTTP-методы в `AutoPaymentController`

**Где:** `AutoPaymentController.java`

**Что было:**
- `updateAutoPayment` использует `@PatchMapping` — по спецификации `PUT /api/v1/auto-payments/{id}`
- `updateAutoPaymentStatus` использует `@PutMapping` — по спецификации `PATCH /api/v1/auto-payments/{id}/status`

**Исправление:** Заменить `@PatchMapping` → `@PutMapping` для обновления и `@PutMapping` → `@PatchMapping` для смены статуса

---

### 5. `AutoPaymentResponse` — неправильные типы полей

**Где:** `AutoPaymentResponse.java`

**Проблема 1:** Даты (`lastExecutionAt`, `nextExecutionAt`, `createdAt`, `updatedAt`) объявлены как `LocalDate`, по спецификации — `LocalDateTime`

**Проблема 2:** `@NotBlank` применён к не-String полям: `UUID id`, `BigDecimal amount`, `Period period`, `Long customIntervalSeconds`, `AutoPaymentStatus status`. Аннотация `@NotBlank` работает только с `CharSequence` — на других типах полностью игнорируется.

**Исправление:**
- Заменить `LocalDate` → `LocalDateTime`
- Заменить `@NotBlank` → `@NotNull` для не-String полей

---

### 6. `AutoPaymentUpdateRequest.amount` — неправильный тип

**Где:** `AutoPaymentUpdateRequest.java`

**Что было:** `amount` объявлен как `String`

**Исправление:** `String amount` → `BigDecimal amount`

---

### 7. `AutoPaymentUpdateRequest` — лишнее поле `id`

**Где:** `AutoPaymentUpdateRequest.java`

**Что было:** `@NotBlank UUID id` в теле запроса

**Исправление:** Удалить поле `id` — оно уже есть в URL-пути `/api/v1/auto-payments/{id}`

---

### 8. `StatusUpdateRequest` — лишнее поле `id`

**Где:** `StatusUpdateRequest.java`

**Что было:** `@NotBlank UUID id` в теле запроса

**Исправление:** Удалить поле `id` — оно уже есть в URL-пути `/api/v1/auto-payments/{id}/status`

---

### 9. `OperationResponse` — неправильная структура

**Где:** `OperationResponse.java`

**Что было:** Поле `AutoPayment autoPayment`

**Исправление:** Поле `UUID autoPaymentId` — по спецификации возвращается ID автоплатежа, а не весь объект

---

### 10. `ErrorResponse` — пустой record

**Где:** `ErrorResponse.java`

**Что было:** `public record ErrorResponse() {}`

**Исправление:** По спецификации RFC 7807 Problem Details должен содержать поля:
```json
{
  "type": "about:blank",
  "title": "Описание ошибки",
  "status": 400,
  "detail": "Подробное описание",
  "instance": "/api/v1/auto-payments"
}
```

---

## ИТОГ

Приложение **НЕ запустится** из-за критических ошибок:
1. Дубликат маппинга GET-эндпоинта
2. `@RequestParam` вместо `@PathVariable` в `OperationController`
3. Перепутанные HTTP-методы PATCH/PUT
