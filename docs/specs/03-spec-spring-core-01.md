# Спецификация REST API — Spring Core (IoC, DI, AOP)

## Структура файлов проекта

```
com.auto_payments
├── config/
│   └── AutoPaymentsConfig.java      — @Configuration, @Bean методы
├── service/
│   ├── AutoPaymentService.java      — @Service, бизнес-логика
│   └── OperationService.java        — @Service, бизнес-логика операций
├── controller/
│   └── AutoPaymentController.java   — @RestController
├── aspect/
│   ├── LoggingAspect.java           — @Aspect, @Before, @AfterReturning
│   └── AuditingAspect.java          — @Aspect, @AfterReturning (updatedAt)
├── event/
│   ├── AutoPaymentCreatedEvent.java — событие создания
│   ├── AutoPaymentDeletedEvent.java — событие удаления
│   ├── AutoPaymentStatusChangedEvent.java — событие смены статуса
│   └── AutoPaymentExecutedEvent.java — событие выполнения
├── listener/
│   └── ApplicationEventListener.java — @EventListener
├── repository/
│   ├── AutoPaymentRepository.java   — JpaRepository (из Stage 2)
│   └── OperationRepository.java     — JpaRepository (из Stage 2)
├── model/
│   ├── AutoPayment.java             — @Entity (из Stage 2)
│   ├── Operation.java               — @Entity (из Stage 2)
│   ├── Period.java                  — Enum
│   └── AutoPaymentStatus.java       — Enum
├── dto/
│   ├── AutoPaymentCreateRequest.java
│   ├── AutoPaymentUpdateRequest.java
│   ├── AutoPaymentResponse.java
│   ├── StatusUpdateRequest.java
│   └── ErrorResponse.java
└── AutoPaymentsApplication.java
```

## 1. Общие сведения

### Теория (roadmap)

- [X] IoC (Inversion of Control) контейнер
- [X] DI (Dependency Injection) — constructor, field, setter

| Параметр         | Значение                                                        |
|------------------|-----------------------------------------------------------------|
| Тема             | Spring Core                                                     |
| Подтемы roadmap  | IoC контейнер, DI, Bean lifecycle, @Component/@Service/@Repository, @Configuration/@Bean, @Autowired/@Qualifier/@Primary, AOP, SpEL, Event-driven |
| Уровень          | Senior Java — глубокое понимание IoC/DI                         |

---

### Теория (roadmap)

- [X] @Component, @Service, @Repository, @Controller, @RestController
- [X] @Autowired, @Qualifier, @Primary
- [X] Bean lifecycle и BeanFactory vs ApplicationContext
- [X] Bean scopes: singleton, prototype, request, session, application, websocket

## 2. Сущности (из Stage 2 — JPA)

> Сущности определены в `02-spec-spring-data-jpa-01.md`. Здесь — справочная таблица.

### 2.1. Автоплатёж (AutoPayment)

| Поле               | Тип              | Ограничения                                       | Nullable | Описание                                          |
|--------------------|------------------|---------------------------------------------------|----------|---------------------------------------------------|
| `id`               | `String (UUID)`  | Уникальный идентификатор, генерируется сервером   | Нет      | Идентификатор автоплатежа                         |
| `name`             | `String`         | Длина: 1–255 символов                             | Нет      | Название автоплатежа                              |
| `description`      | `String`         | Длина: 0–1000 символов                            | Да       | Описание автоплатежа                              |
| `amount`           | `BigDecimal`     | Минимум: 0.01                                     | Нет      | Сумма платежа                                     |
| `currency`         | `String`         | ISO 4217 (например, `RUB`, `USD`, `EUR`)          | Нет      | Валюта платежа                                    |
| `period`           | `Enum`           | `DAY`, `WEEK`, `MONTH`, `YEAR`, `CUSTOM`          | Нет      | Периодичность выполнения                          |
| `customIntervalSeconds` | `Long`       | Для `CUSTOM` > 0                                  | Да       | Интервал в секундах для `CUSTOM`                  |
| `status`           | `Enum`           | `ACTIVE`, `PAUSED`, `COMPLETED`, `FAILED`          | Нет      | Текущий статус                                    |
| `lastExecutedAt`   | `LocalDateTime`  | —                                                 | Да       | Время последнего выполнения                       |
| `nextExecutionAt`  | `LocalDateTime`  | —                                                 | Да       | Время следующего выполнения                       |
| `createdAt`        | `LocalDateTime`  | —                                                 | Нет      | Время создания                                    |
| `updatedAt`        | `LocalDateTime`  | —                                                 | Нет      | Время последнего обновления                       |
| `version`          | `Integer`        | Optimistic locking                                | Нет      | Версия для optimistic locking                     |

### 2.2. Операция (Operation)

| Поле               | Тип              | Ограничения                                       | Nullable | Описание                                          |
|--------------------|------------------|---------------------------------------------------|----------|---------------------------------------------------|
| `id`               | `String (UUID)`  | Уникальный идентификатор, генерируется сервером   | Нет      | Идентификатор операции                            |
| `autoPaymentId`    | `String (UUID)`  | Ссылка на автоплатёж                              | Нет      | ID автоплатежа                                    |
| `amount`           | `BigDecimal`     | —                                                 | Нет      | Сумма операции                                    |
| `currency`         | `String`         | ISO 4217                                          | Нет      | Валюта операции                                   |
| `status`           | `Enum`           | `PENDING`, `SUCCESS`, `FAILED`                    | Нет      | Статус выполнения                                 |
| `executedAt`       | `LocalDateTime`  | —                                                 | Нет      | Время выполнения                                  |
| `errorMessage`     | `String`         | Длина: 0–2000 символов                            | Да       | Сообщение об ошибке                               |
| `createdAt`        | `LocalDateTime`  | —                                                 | Нет      | Время создания записи                             |

---

### Теория (roadmap)

- [X] @Configuration, @Bean
- [X] BeanPostProcessor, BeanFactoryPostProcessor

## 3. Архитектура слоёв (IoC/DI)

### 3.1. Слои приложения

```
com.auto_payments
├── config/          — @Configuration классы
├── controller/      — @RestController
├── service/         — @Service (бизнес-логика)
├── repository/      — JpaRepository (из Stage 2)
├── model/           — @Entity сущности
├── dto/             — DTO классы
├── event/           — Spring events
├── aspect/          — @Aspect AOP
└── listener/        — @EventListener
```

### 3.2. Bean-компоненты

| Компонент              | Аннотация        | Scope     | Описание                                      |
|------------------------|------------------|-----------|-----------------------------------------------|
| `AutoPaymentsConfig`   | `@Configuration` | singleton | Конфигурация приложения, @Bean методы         |
| `AutoPaymentService`   | `@Service`       | singleton | Бизнес-логика автоплатежей                    |
| `OperationService`     | `@Service`       | singleton | Бизнес-логика операций                        |
| `AutoPaymentController`| `@RestController`| singleton | REST контроллер                               |
| `LoggingAspect`        | `@Aspect`        | singleton | AOP логирование вызовов                       |
| `ApplicationEventListener` | `@Component` | singleton | Обработка Spring events                       |

> Репозитории (`AutoPaymentRepository`, `OperationRepository`) создаются автоматически Spring Data JPA (из Stage 2).

---

### Теория (roadmap)

- [X] @RequestBody, @ResponseBody, @PathVariable, @RequestParam (практика)

## 4. Сервисы (бизнес-логика)

> Сервисы работают с JPA repositories, созданными в Stage 2.

### 4.1. AutoPaymentService

**Аннотация:** `@Service` + `@Transactional`

**Зависимости (Constructor DI):**

| Зависимость            | Тип                        | Описание                                      |
|------------------------|----------------------------|-----------------------------------------------|
| `autoPaymentRepository`| `AutoPaymentRepository`    | JPA репозиторий автоплатежей                  |
| `operationRepository`  | `OperationRepository`      | JPA репозиторий операций                      |
| `eventPublisher`       | `ApplicationEventPublisher`| Публикатор событий                            |

**Методы:**

| Метод                    | Описание                                          |
|--------------------------|---------------------------------------------------|
| `create(AutoPaymentCreateRequest)` | Создать автоплатёж, опубликовать `AutoPaymentCreatedEvent` |
| `findById(String)`       | Найти по ID                                       |
| `findAll(AutoPaymentFilter, Pageable)` | Найти с фильтрацией и пагинацией      |
| `update(String, AutoPaymentUpdateRequest)` | Обновить автоплатёж, обновить `updatedAt` |
| `delete(String)`         | Удалить автоплатёж, опубликовать `AutoPaymentDeletedEvent` |
| `changeStatus(String, StatusUpdateRequest)` | Сменить статус, опубликовать `AutoPaymentStatusChangedEvent` |
| `executePayment(String)` | Выполнить автоплатёж, создать Operation           |

**Условия валидации в сервисе:**

- `customIntervalSeconds` > 0 для `period == CUSTOM`
- Статусные переходы: `ACTIVE` → `PAUSED`, `PAUSED` → `ACTIVE`, `FAILED` → `ACTIVE`
- Нельзя удалить `ACTIVE` автоплатёж (Conflict)
- Нельзя изменить `period` у `COMPLETED` автоплатежа (Conflict)

### 4.2. OperationService

**Аннотация:** `@Service`

**Зависимости (Constructor DI):**

| Зависимость            | Тип                        | Описание                                      |
|------------------------|----------------------------|-----------------------------------------------|
| `operationRepository`  | `OperationRepository`    | JPA репозиторий операций                      |

**Методы:**

| Метод                    | Описание                                          |
|--------------------------|---------------------------------------------------|
| `findByAutoPaymentId(String, Pageable)` | Операции автоплатежа с пагинацией |
| `findById(String)`       | Найти операцию по ID                              |

---

### Теория (roadmap)

- [X] Event-driven architecture в Spring

## 5. Spring Events

### 5.1. События приложения

| Событие                        | Триггер                                    |
|--------------------------------|--------------------------------------------|
| `AutoPaymentCreatedEvent`      | После создания автоплатежа в сервисе       |
| `AutoPaymentDeletedEvent`      | После удаления автоплатежа в сервисе       |
| `AutoPaymentStatusChangedEvent`| После изменения статуса в сервисе          |
| `AutoPaymentExecutedEvent`     | После выполнения автоплатежа (Stage 8)     |

### 5.2. Пример события

```json
{
  "eventType": "AUTO_PAYMENT_CREATED",
  "autoPaymentId": "550e8400-e29b-41d4-a716-446655440000",
  "timestamp": "2026-12-14T12:00:00",
  "details": {
    "name": "Оплата подписки",
    "amount": 299.99,
    "period": "MONTH"
  }
}
```

### 5.3. Listener

**ApplicationEventListener** — `@Component` с `@EventListener` методами:

| Метод-обработчик       | Слушает событие                        | Действие                               |
|------------------------|----------------------------------------|----------------------------------------|
| `onAutoPaymentCreated` | `AutoPaymentCreatedEvent`              | Логирование, запись в audit log        |
| `onAutoPaymentDeleted` | `AutoPaymentDeletedEvent`              | Логирование, очистка кэша              |
| `onStatusChanged`      | `AutoPaymentStatusChangedEvent`        | Логирование, уведомление               |

---

### Теория (roadmap)

- [X] AOP: AspectJ, @Aspect, @Before, @After, @Around

## 6. AOP — Логирование

### 6.1. Aspect: LoggingAspect

**Pointcut:** `execution(* com.auto_payments.service.*.*(..))`

**Advice:**

| Advice       | Когда срабатывает                          | Что логирует                          |
|--------------|--------------------------------------------|---------------------------------------|
| `@Before`    | Перед вызовом метода сервиса               | Имя метода, входные параметры         |
| `@AfterReturning` | После успешного завершения метода     | Возвращаемое значение                 |
| `@AfterThrowing` | При выбросе исключения                | Исключение, стек-трейс                |
| `@Around`    | Обёртка вызова метода                      | Время выполнения, метрики             |

### 6.2. Aspect: AuditingAspect

**Pointcut:** `execution(* com.auto_payments.service.AutoPaymentService.update*(..))`

**Advice:** `@AfterReturning` — обновление поля `updatedAt` у сущности

---

### Теория (roadmap)

- [X] Spring Expression Language (SpEL)
- [X] Resource abstraction и PropertySource

## 7. Configuration (SpEL, @Bean)

### 7.1. AutoPaymentsConfig

| Bean                 | Тип                     | Описание                                      |
|----------------------|-------------------------|-----------------------------------------------|
| `eventPublisher`     | `ApplicationEventPublisher` | Извлекается из контекста Spring           |
| `schedulingExecutor` | `ThreadPoolTaskScheduler` | Планировщик (Stage 8)                        |

> Репозитории создаются автоматически Spring Data JPA. `@EnableJpaRepositories` не нужен (auto-configuration из Stage 5).

### 7.2. SpEL примеры

```yaml
app:
  logging:
    enabled: true
    level: INFO
  event:
    async: false
```

---

### Теория (roadmap)

- [X] (нет специальных тем)

## 8. Ограничения

| Ограничение            | Значение                                    |
|------------------------|---------------------------------------------|
| Максимальный размер тела | 16 KB                                      |
| Максимальный размер страницы | 100 записей                              |
| Допустимые валюты      | ISO 4217 (`RUB`, `USD`, `EUR`, `GBP`, `JPY`) |
| Минимальная сумма      | 0.01                                        |
| Хранилище              | PostgreSQL (JPA repositories)               |

---

### Теория (roadmap)

- [X] (нет специальных тем)

## 9. Enum-значения

### Period

`DAY`, `WEEK`, `MONTH`, `YEAR`, `CUSTOM`

### AutoPaymentStatus

`ACTIVE`, `PAUSED`, `COMPLETED`, `FAILED`

### OperationStatus

`PENDING`, `SUCCESS`, `FAILED`

---

### Теория (roadmap)

- [X] Bean scopes: singleton, prototype, request, session, application, websocket (практика)

## 10. Bean Scopes

| Bean                 | Scope     | Обоснование                                   |
|----------------------|-----------|-----------------------------------------------|
| `AutoPaymentsConfig` | singleton | Конфигурация приложения, один экземпляр       |
| `AutoPaymentService` | singleton | Stateless сервис                              |
| `OperationService`   | singleton | Stateless сервис                              |
| `AutoPaymentController` | singleton | Stateless контроллер                        |
| `LoggingAspect`      | singleton | AOP аспекты всегда singleton                  |

> Репозитории Spring Data JPA — singleton по умолчанию.

---

### Теория (roadmap)

- [X] Bean lifecycle и BeanFactory vs ApplicationContext (практика)

## 11. Bean Lifecycle

| Фаза                 | Механизм                                  |
|----------------------|-------------------------------------------|
| Instantiation        | `@Bean` метод или `@Component` сканирование |
| Population           | `@Autowired` constructor injection        |
| Initialization       | `@PostConstruct`, `InitializingBean`      |
| Destruction          | `@PreDestroy`, `DisposableBean`           |

---

### Теория (roadmap)

- [X] DI (Dependency Injection) — constructor, field, setter (практика)

## 12. Dependency Injection

| Механизм             | Использование                           |
|----------------------|-----------------------------------------|
| Constructor DI       | Предпочтительный, в сервисах и контроллерах |
| `@Qualifier`         | При нескольких бинах одного типа        |
| `@Primary`           | Bean по умолчанию                       |

---

### Теория (roadmap)

- [X] HTTP status codes: 2xx, 3xx, 4xx, 5xx (справочно)

## 13. HTTP-статусы (сводка)

| Код   | Значение                        |
|-------|---------------------------------|
| 200   | OK — запрос выполнен успешно    |
| 201   | Created — ресурс создан         |
| 204   | No Content — ресурс удалён      |
| 400   | Bad Request — неверный формат   |
| 404   | Not Found — ресурс не найден    |
| 422   | Unprocessable Entity — ошибка валидации |
| 500   | Internal Server Error           |
