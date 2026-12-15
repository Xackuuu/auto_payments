# Спецификация REST API — Spring Core (IoC, DI, AOP)

## 1. Общие сведения

### Теория (roadmap)

- [ ] IoC (Inversion of Control) контейнер
- [ ] DI (Dependency Injection) — constructor, field, setter

| Параметр         | Значение                                                        |
|------------------|-----------------------------------------------------------------|
| Тема             | Spring Core                                                     |
| Подтемы roadmap  | IoC контейнер, DI, Bean lifecycle, @Component/@Service/@Repository, @Configuration/@Bean, @Autowired/@Qualifier/@Primary, AOP, SpEL, Event-driven |
| Уровень          | Senior Java — глубокое понимание IoC/DI                         |

---

### Теория (roadmap)

- [ ] @Component, @Service, @Repository, @Controller, @RestController
- [ ] @Autowired, @Qualifier, @Primary
- [ ] Bean lifecycle и BeanFactory vs ApplicationContext
- [ ] Bean scopes: singleton, prototype, request, session, application, websocket

## 2. Сущности проекта (in-memory)

### 2.1. Автоплатёж (AutoPayment — in-memory)

| Поле               | Тип              | Ограничения                                       | Nullable | Описание                                          |
|--------------------|------------------|---------------------------------------------------|----------|---------------------------------------------------|
| `id`               | `String (UUID)`  | Уникальный идентификатор, генерируется сервером   | Нет      | Идентификатор автоплатежа                         |
| `name`             | `String`         | Длина: 1–255 символов                             | Нет      | Название автоплатежа                              |
| `description`      | `String`         | Длина: 0–1000 символов                            | Да       | Описание автоплатежа                              |
| `amount`           | `BigDecimal`     | Минимум: 0.01                                     | Нет      | Сумма платежа                                     |
| `currency`         | `String`         | ISO 4217 (например, `RUB`, `USD`, `EUR`)          | Нет      | Валюта платежа                                    |
| `period`           | `Enum`           | `MINUTE`, `HOUR`, `WEEK`, `MONTH`, `YEAR`         | Нет      | Периодичность выполнения                          |
| `secondOfMinute`   | `Integer`        | 0–59                                              | Да*      | Секунда минуты для `MINUTE`                       |
| `minuteOfHour`     | `Integer`        | 0–59                                              | Да*      | Минута часа для `HOUR`                            |
| `dayOfWeek`        | `Enum`           | `MONDAY`–`SUNDAY`                                 | Да*      | День недели для `WEEK`                            |
| `hourOfDay`        | `Integer`        | 0–23                                              | Да*      | Час дня для `WEEK`, `MONTH`, `YEAR`               |
| `dayOfMonth`       | `Integer`        | 1–31                                              | Да*      | День месяца для `MONTH`, `YEAR`                   |
| `month`            | `Enum`           | `JANUARY`–`DECEMBER`                              | Да*      | Месяц для `YEAR`                                  |
| `status`           | `Enum`           | `ACTIVE`, `PAUSED`, `COMPLETED`, `FAILED`          | Нет      | Текущий статус                                    |
| `lastExecutedAt`   | `LocalDateTime`  | —                                                 | Да       | Время последнего выполнения                       |
| `nextExecutionAt`  | `LocalDateTime`  | —                                                 | Да       | Время следующего выполнения                       |
| `createdAt`        | `LocalDateTime`  | —                                                 | Нет      | Время создания                                    |
| `updatedAt`        | `LocalDateTime`  | —                                                 | Нет      | Время последнего обновления                       |

> *Поля зависят от `period`.

---

### Теория (roadmap)

- [ ] @Configuration, @Bean
- [ ] BeanPostProcessor, BeanFactoryPostProcessor

## 3. Архитектура слоёв (IoC/DI)

### 3.1. Слои приложения

```
com.auto_payments
├── config/          — @Configuration классы
├── controller/      — @RestController
├── service/         — @Service
├── repository/      — in-memory storage (@Repository)
├── model/           — сущности
├── dto/             — DTO классы
├── event/           — Spring events
├── aspect/          — @Aspect AOP
└── listener/        — @EventListener
```

### 3.2. Bean-компоненты

| Компонент              | Аннотация        | Scope     | Описание                                      |
|------------------------|------------------|-----------|-----------------------------------------------|
| `AutoPaymentsConfig`   | `@Configuration` | singleton | Конфигурация приложения, @Bean методы         |
| `InMemoryStorage`      | `@Repository`    | singleton | In-memory хранилище (ConcurrentHashMap)       |
| `AutoPaymentService`   | `@Service`       | singleton | Бизнес-логика автоплатежей                    |
| `AutoPaymentController`| `@RestController`| singleton | REST контроллер                               |
| `LoggingAspect`        | `@Aspect`        | singleton | AOP логирование вызовов                       |
| `ApplicationEventListener` | `@Component` | singleton | Обработка Spring events                       |

---

### Теория (roadmap)

- [ ] @RequestBody, @ResponseBody, @PathVariable, @RequestParam (практика)

## 4. Эндпоинты (базовые CRUD)

> На этом этапе эндпоинты работают с in-memory хранилищем.

### 4.1. Создание автоплатежа

```
POST /api/v1/auto-payments
```

**Тело запроса:**

| Поле               | Тип              | Обязательно | Описание                                        |
|--------------------|------------------|-------------|-------------------------------------------------|
| `name`             | `String`         | Да          | Название автоплатежа                            |
| `description`      | `String`         | Нет         | Описание                                        |
| `amount`           | `BigDecimal`     | Да          | Сумма платежа                                   |
| `currency`         | `String`         | Да          | Валюта (ISO 4217)                               |
| `period`           | `Enum`           | Да          | Периодичность                                   |
| `secondOfMinute`   | `Integer`        | Зависит     | Секунда (для `MINUTE`)                          |
| `minuteOfHour`     | `Integer`        | Зависит     | Минута (для `HOUR`)                             |
| `dayOfWeek`        | `Enum`           | Зависит     | День недели (для `WEEK`)                        |
| `hourOfDay`        | `Integer`        | Зависит     | Час (для `WEEK`, `MONTH`, `YEAR`)               |
| `dayOfMonth`       | `Integer`        | Зависит     | День месяца (для `MONTH`, `YEAR`)               |
| `month`            | `Enum`           | Зависит     | Месяц (для `YEAR`)                              |

**Ответ — `201 Created`:**

```json
{
  "id": "550e8400-e29b-41d4-a716-446655440000",
  "name": "Оплата подписки",
  "description": "Ежемесячная оплата облачного хранилища",
  "amount": 299.99,
  "currency": "RUB",
  "period": "MONTH",
  "dayOfMonth": 15,
  "hourOfDay": 10,
  "status": "ACTIVE",
  "lastExecutedAt": null,
  "nextExecutionAt": "2026-01-15T10:00:00",
  "createdAt": "2026-12-14T12:00:00",
  "updatedAt": "2026-12-14T12:00:00"
}
```

**Ошибки:**

| Код | Условие                                                |
|-----|--------------------------------------------------------|
| 400 | Неверный формат тела запроса                           |
| 422 | Ошибка валидации                                       |

---

### 4.2. Получение автоплатежа по ID

```
GET /api/v1/auto-payments/{id}
```

**Ответ — `200 OK` / `404 Not Found`**

---

### 4.3. Получение списка автоплатежей

```
GET /api/v1/auto-payments
```

**Query-параметры:**

| Параметр    | Тип       | Обязательно | Описание                                       |
|-------------|-----------|-------------|------------------------------------------------|
| `status`    | `String`  | Нет         | Фильтр по статусу                              |
| `period`    | `String`  | Нет         | Фильтр по периодичности                        |
| `page`      | `Integer` | Нет         | Номер страницы (по умолчанию: 0)               |
| `size`      | `Integer` | Нет         | Размер страницы (по умолчанию: 20, макс.: 100) |
| `sort`      | `String`  | Нет         | Сортировка: `field:ASC` или `field:DESC`       |

**Ответ — `200 OK`:**

```json
{
  "content": [...],
  "page": {
    "number": 0,
    "size": 20,
    "totalElements": 1,
    "totalPages": 1
  }
}
```

---

### 4.4. Обновление автоплатежа

```
PUT /api/v1/auto-payments/{id}
```

**Ответ — `200 OK` / `404 Not Found` / `422 Unprocessable Entity`**

---

### 4.5. Удаление автоплатежа

```
DELETE /api/v1/auto-payments/{id}
```

**Ответ — `204 No Content` / `404 Not Found`**

---

### 4.6. Изменение статуса

```
PATCH /api/v1/auto-payments/{id}/status
```

**Тело запроса:**

```json
{
  "status": "PAUSED"
}
```

**Ответ — `200 OK` / `404 Not Found` / `422 Unprocessable Entity`**

---

### Теория (roadmap)

- [ ] Event-driven architecture в Spring

## 5. Spring Events

### 5.1. События приложения

| Событие                        | Триггер                                    |
|--------------------------------|--------------------------------------------|
| `AutoPaymentCreatedEvent`      | После создания автоплатежа                  |
| `AutoPaymentDeletedEvent`      | После удаления автоплатежа                  |
| `AutoPaymentStatusChangedEvent`| После изменения статуса                     |
| `AutoPaymentExecutedEvent`     | После выполнения автоплатежа (Stage 7)     |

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

---

### Теория (roadmap)

- [ ] AOP: AspectJ, @Aspect, @Before, @After, @Around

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

**Advice:** `@AfterReturning` — обновление поля `updatedAt`

---

### Теория (roadmap)

- [ ] Spring Expression Language (SpEL)
- [ ] Resource abstraction и PropertySource

## 7. Configuration (SpEL, @Bean)

### 7.1. AutoPaymentsConfig

| Bean                 | Тип                     | Описание                                      |
|----------------------|-------------------------|-----------------------------------------------|
| `storage`            | `ConcurrentHashMap`     | In-memory хранилище                           |
| `eventPublisher`     | `ApplicationEventPublisher` | Извлекается из контекста                   |
| `schedulingExecutor` | `ThreadPoolTaskScheduler` | Планировщик (Stage 7)                        |

### 7.2. SpEL примеры

```yaml
app:
  storage:
    initial-capacity: 1000
    load-factor: 0.75
  logging:
    enabled: true
    level: INFO
```

---

### Теория (roadmap)

- [ ] (нет специальных тем)

## 8. Ограничения

| Ограничение            | Значение                                    |
|------------------------|---------------------------------------------|
| Максимальный размер тела | 16 KB                                      |
| Максимальный размер страницы | 100 записей                              |
| Допустимые валюты      | ISO 4217 (`RUB`, `USD`, `EUR`, `GBP`, `JPY`) |
| Минимальная сумма      | 0.01                                        |
| Хранилище              | In-memory (`ConcurrentHashMap`)             |

---

### Теория (roadmap)

- [ ] (нет специальных тем)

## 9. Enum-значения

### Period

`MINUTE`, `HOUR`, `WEEK`, `MONTH`, `YEAR`

### DayOfWeek

`MONDAY`, `TUESDAY`, `WEDNESDAY`, `THURSDAY`, `FRIDAY`, `SATURDAY`, `SUNDAY`

### Month

`JANUARY`, `FEBRUARY`, `MARCH`, `APRIL`, `MAY`, `JUNE`, `JULY`, `AUGUST`, `SEPTEMBER`, `OCTOBER`, `NOVEMBER`, `DECEMBER`

### AutoPaymentStatus

`ACTIVE`, `PAUSED`, `COMPLETED`, `FAILED`

---

### Теория (roadmap)

- [ ] Bean scopes: singleton, prototype, request, session, application, websocket (практика)

## 10. Bean Scopes

| Bean                 | Scope     | Обоснование                                   |
|----------------------|-----------|-----------------------------------------------|
| `AutoPaymentsConfig` | singleton | Конфигурация приложения, один экземпляр       |
| `InMemoryStorage`    | singleton | Единое хранилище для всех запросов            |
| `AutoPaymentService` | singleton | Stateless сервис                              |
| `AutoPaymentController` | singleton | Stateless контроллер                         |
| `LoggingAspect`      | singleton | AOP аспекты всегда singleton                  |

---

### Теория (roadmap)

- [ ] Bean lifecycle и BeanFactory vs ApplicationContext (практика)

## 11. Bean Lifecycle

| Фаза                 | Механизм                                  |
|----------------------|-------------------------------------------|
| Instantiation        | `@Bean` метод или `@Component` сканирование |
| Population           | `@Autowired` constructor injection        |
| Initialization       | `@PostConstruct`, `InitializingBean`      |
| Destruction          | `@PreDestroy`, `DisposableBean`           |

---

### Теория (roadmap)

- [ ] DI (Dependency Injection) — constructor, field, setter (практика)

## 12. Dependency Injection

| Механизм             | Использование                           |
|----------------------|-----------------------------------------|
| Constructor DI       | Предпочтительный, в сервисах и контроллерах |
| `@Qualifier`         | При нескольких бинах одного типа        |
| `@Primary`           | Bean по умолчанию                       |

---

### Теория (roadmap)

- [ ] HTTP status codes: 2xx, 3xx, 4xx, 5xx (справочно)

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
