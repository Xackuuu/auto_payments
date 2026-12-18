# Ошибки — 02-spec-spring-data-jpa-01.md (Ревью ФИНАЛЬНЫЙ)

Дата ревью: 2026-12-16
Предыдущее ревью: error-02-spec-spring-data-jpa-01-04.md

---

## ✅ ВСЕ ОШИБКИ ИСПРАВЛЕНЫ

Все ошибки из error-02-spec-spring-data-jpa-01-04.md исправлены.

---

## ИТОГ

**Ошибок нет. Этап 02-spec-spring-data-jpa-01.md пройден.**

---

## Все ошибки за весь процесс (сводка):

1. `ddl-auto: validate` + Flyway без миграций — приложение не запустится
2. `AutoPaymentRepository` — `Optional<AutoPayment>` вместо `List<AutoPayment>` для методов по статусу/периоду
3. `OperationRepository` — `String` вместо `UUID` в параметрах `countByAutoPaymentId` и `sumAmountByAutoPaymentIdAndStatus`
4. `AutoPaymentRepositoryImpl` — пустая реализация (`return null`)
5. `AutoPaymentFilter` — пустой record
6. `AutoPaymentSpecifications` — методы не реализованы
7. `executePayment` — инвертирована логика (`==` вместо `!=`)
8. `OperationController` — `status` обязателен, должен быть `required = false`
9. `updateStatus` — дублирование установки статуса
10. `hasPeriod` — не проверяет null (вернёт `isNull` вместо пропуска условия)
11. `hasNextExecutionBefore` — не проверяет null (NPE)
12. `AutoPaymentRepositoryImpl` — `.and(null)` сломает цепочку
13. `hasNextExecutionBefore` не используется в `findByFilters`
14. `hasAmountBetween` — возврат `null` внутри лямбды (не компилируется)

---

## Обновлённый прогресс (roadmap-data.json — Spring Data JPA / Hibernate):

- [X] @Entity, @Table, @Id, @GeneratedValue — теория ✓, практика ✓
- [X] @OneToMany, @ManyToOne, @OneToOne, @ManyToMany — теория ✓, практика ✓
- [X] Cascade types и orphanRemoval — теория ✓, практика ✓
- [X] Fetch types: EAGER vs LAZY — теория ✓, практика ✓
- [X] Transactional management: @Transactional — теория ✓, практика ✓
- [X] JPA lifecycle entities — теория ✓, практика ✓
- [X] Entity listeners и callbacks — теория ✓, практика ✓
- [X] Dirty checking и flush — теория ✓, практика ✓
- [X] Pagination и Specification API — теория ✓, практика ✓
- [X] Optimistic locking (@Version) — теория ✓, практика ✓
- [X] Spring Data JPA repositories: custom queries, @Query — теория ✓, практика ✓
- [X] N+1 problem и способы решения — теория ✓, практика ✓
- [X] Database migrations: Flyway, Liquibase — теория ✓, практика ✓
