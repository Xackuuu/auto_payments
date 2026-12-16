# Ошибки — 01-spec-rest-api-01.md (Ревью 5 — ФИНАЛЬНЫЙ)

Дата ревью: 2026-12-16
Предыдущее ревью: error-01-spec-rest-api-01-04.md

---

## ✅ ВСЕ ОШИБКИ ИСПРАВЛЕНЫ

Все 3 ошибки из ревью 4 исправлены:
- `@PathVariable UUID uuid` добавлен в `getOperationsPage` ✓
- Путь `@GetMapping("/auto-payments/{uuid}/operations")` исправлен ✓
- Запятая удалена ✓

---

## ИТОГ

**Ошибок нет. Этап 01-spec-rest-api-01.md пройден.**

---

## Все ошибки за весь процесс (сводка):

1. Дубликат `@GetMapping("/auto-payments/{uuid}")` — два метода с одинаковым маппингом
2. `OperationController` — `@RequestParam String uuid` вместо `@PathVariable UUID uuid`
3. `OperationController` — путь `/api/v1/auto-payments` вместо `/api/v1/operations`
4. Перепутаны HTTP-методы: `@PatchMapping` вместо `@PutMapping` и наоборот
5. `AutoPaymentResponse` — `LocalDate` вместо `LocalDateTime`
6. `AutoPaymentResponse` — `@NotBlank` на не-String полях вместо `@NotNull`
7. `AutoPaymentUpdateRequest.amount` — `String` вместо `BigDecimal`
8. `AutoPaymentUpdateRequest` — лишнее поле `id`
9. `StatusUpdateRequest` — лишнее поле `id`
10. `OperationResponse` — `AutoPayment autoPayment` вместо `UUID autoPaymentId`
11. `ErrorResponse` — пустой record вместо RFC 7807
12. `OperationController` — `@PathVariable String uuid` вместо `UUID`
13. `OperationController` — двойной `/api/v1` в пути
14. `OperationController` — `uuid` дублирован как `@RequestParam` и `@PathVariable`
15. `OperationController` — `uuid` из пути не извлекался (отсутствовал `@PathVariable`)
16. Лишняя запятая в параметрах метода
