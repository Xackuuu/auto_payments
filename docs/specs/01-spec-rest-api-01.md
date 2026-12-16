# Спецификация REST API — Автоплатежи

## Структура файлов проекта

```
com.auto_payments
├── model/
│   ├── AutoPayment.java          — сущность автоплатежа
│   ├── Operation.java            — сущность операции
│   ├── Period.java               — enum периодичности
│   ├── AutoPaymentStatus.java    — enum статусов
│   └── OperationStatus.java      — enum статусов операций
├── dto/
│   ├── AutoPaymentCreateRequest.java  — DTO создания
│   ├── AutoPaymentUpdateRequest.java  — DTO обновления
│   ├── AutoPaymentResponse.java       — DTO ответа
│   └── StatusUpdateRequest.java       — DTO смены статуса
├── controller/
│   ├── AutoPaymentController.java    — REST контроллер
│   └── OperationController.java      — REST контроллер операций
├── service/
│   ├── AutoPaymentService.java       — сервис автоплатежей
│   └── OperationService.java         — сервис операций
├── repository/
│   ├── AutoPaymentRepository.java    — репозиторий
│   └── OperationRepository.java      — репозиторий операций
├── exception/
│   ├── ResourceNotFoundException.java — 404
│   ├── ConflictException.java         — 409
│   └── InvalidStatusTransitionException — 422
├── dto/
│   └── ErrorResponse.java              — формат ошибок
└── AutoPaymentsApplication.java        — точка входа
```

## 1. Общие сведения

### Теория (roadmap)

- [X] REST architectural constraints
- [X] HTTP methods: GET, POST, PUT, PATCH, DELETE, HEAD, OPTIONS
- [X] HTTP status codes: 2xx, 3xx, 4xx, 5xx
- [X] Resource naming conventions

| Параметр         | Значение                                                        |
|------------------|-----------------------------------------------------------------|
| Сервис           | Auto Payments                                                   |
| Версия           | 1.0.0                                                           |
| База данных      | PostgreSQL (временно — in-memory для локальной разработки)      |
| Формат тела      | JSON (`application/json`)                                       |
| Кодировка        | UTF-8                                                           |
| Аутентификация  | Отсутствует (на данном этапе)                                   |

---

### Теория (roadmap)

- [X] Resource modeling и domain-driven design
- [X] Nested resources и коллекции

## 2. Сущности

### 2.1. Автоплатёж (AutoPayment)

| Поле               | Тип              | Ограничения                                       | Nullable | Описание                                          |
|--------------------|------------------|---------------------------------------------------|----------|---------------------------------------------------|
| `id`               | `String (UUID)`  | Уникальный идентификатор, генерируется сервером   | Нет      | Идентификатор автоплатежа                         |
| `name`             | `String`         | Длина: 1–255 символов                             | Нет      | Название автоплатежа                              |
| `description`      | `String`         | Длина: 0–1000 символов                            | Да       | Описание автоплатежа                              |
| `amount`           | `BigDecimal`     | Минимум: 0.01                                     | Нет      | Сумма платежа                                     |
| `currency`         | `String`         | ISO 4217 (например, `RUB`, `USD`, `EUR`)          | Нет      | Валюта платежа                                    |
| `period`                     | `Enum`           | `DAY`, `WEEK`, `MONTH`, `YEAR`, `CUSTOM`         | Нет      | Периодичность выполнения                          |
| `customIntervalSeconds`      | `Long`           | Для `CUSTOM` > 0                                 | Да*      | Интервал в секундах для `CUSTOM`                  |
| `status`           | `Enum`           | `ACTIVE`, `PAUSED`, `COMPLETED`, `FAILED`          | Нет      | Текущий статус                                    |
| `lastExecutedAt`   | `LocalDateTime`  | —                                                 | Да       | Время последнего выполнения                       |
| `nextExecutionAt`  | `LocalDateTime`  | —                                                 | Да       | Время следующего выполнения                       |
| `createdAt`        | `LocalDateTime`  | —                                                 | Нет      | Время создания                                    |
| `updatedAt`        | `LocalDateTime`  | —                                                 | Нет      | Время последнего обновления                       |

> *Поля зависят от `period`. Для `CUSTOM` заполняется `customIntervalSeconds` (интервал в секундах).

### 2.2. Операция (Operation) — результат выполнения автоплатежа

| Поле               | Тип              | Ограничения                                       | Nullable | Описание                                          |
|--------------------|------------------|---------------------------------------------------|----------|---------------------------------------------------|
| `id`               | `String (UUID)`  | Уникальный идентификатор, генерируется сервером   | Нет      | Идентификатор операции                            |
| `autoPaymentId`    | `String (UUID)`  | Ссылка на автоплатёж                              | Нет      | ID автоплатежа, который выполнил операцию          |
| `amount`           | `BigDecimal`     | —                                                 | Нет      | Сумма операции                                    |
| `currency`         | `String`         | ISO 4217                                          | Нет      | Валюта операции                                   |
| `status`           | `Enum`           | `PENDING`, `SUCCESS`, `FAILED`                    | Нет      | Статус выполнения                                 |
| `executedAt`       | `LocalDateTime`  | —                                                 | Нет      | Время выполнения                                  |
| `errorMessage`     | `String`         | Длина: 0–2000 символов                            | Да       | Сообщение об ошибке (если `FAILED`)               |
| `createdAt`        | `LocalDateTime`  | —                                                 | Нет      | Время создания записи                             |

---

### Теория (roadmap)

- [X] Error response format (RFC 7807 Problem Details)

## 3. Формат ошибок

### 3.1. Единый формат ошибки (RFC 7807 Problem Details)

```json
{
  "type": "about:blank",
  "title": "Описание ошибки",
  "status": 400,
  "detail": "Подробное описание ошибки",
  "instance": "/api/v1/auto-payments"
}
```

### 3.2. Ошибка валидации

```json
{
  "type": "about:blank",
  "title": "Ошибка валидации",
  "status": 422,
  "detail": "Поле 'name' обязательно для заполнения",
  "instance": "/api/v1/auto-payments",
  "errors": [
    {
      "field": "name",
      "message": "Длина должна быть от 1 до 255 символов"
    },
    {
      "field": "amount",
      "message": "Минимальное значение: 0.01"
    }
  ]
}
```

---

### Теория (roadmap)

- [X] Filtering, sorting, pagination
- [X] Batch operations
- [X] Field selection и sparse fieldsets

## 4. Список эндпоинтов

---

### 4.1. Создание автоплатежа

```
POST /api/v1/auto-payments
```

**Тело запроса (AutoPaymentCreateRequest):**

| Поле               | Тип              | Обязательно | Описание                                        |
|--------------------|------------------|-------------|-------------------------------------------------|
| `name`             | `String`         | Да          | Название автоплатежа                            |
| `description`      | `String`         | Нет         | Описание                                        |
| `amount`           | `BigDecimal`     | Да          | Сумма платежа                                   |
| `currency`         | `String`         | Да          | Валюта (ISO 4217)                               |
| `period`              | `Enum`           | Да          | Периодичность                                   |
| `customIntervalSeconds` | `Long`         | Зависит     | Интервал в секундах (для `CUSTOM`)              |

**Условия обязательности полей:**

| `period`  | Обязательные поля                          |
|-----------|--------------------------------------------|
| `DAY`     | —                                          |
| `WEEK`    | —                                          |
| `MONTH`   | —                                          |
| `YEAR`    | —                                          |
| `CUSTOM`  | `customIntervalSeconds` (> 0)              |

**Успешный ответ — `201 Created`:**

```json
{
  "id": "550e8400-e29b-41d4-a716-446655440000",
  "name": "Оплата подписки",
  "description": "Ежемесячная оплата облачного хранилища",
  "amount": 299.99,
  "currency": "RUB",
  "period": "CUSTOM",
  "customIntervalSeconds": 86400,
  "status": "ACTIVE",
  "lastExecutedAt": null,
  "nextExecutionAt": "2026-12-15T00:00:00",
  "createdAt": "2026-12-14T12:00:00",
  "updatedAt": "2026-12-14T12:00:00"
}
```

**Ошибки:**

| Код | Условие                                                |
|-----|--------------------------------------------------------|
| 400 | Неверный формат тела запроса                           |
| 422 | Ошибка валидации (не заполнены обязательные поля)      |
| 422 | `customIntervalSeconds` должно быть > 0 для `CUSTOM`

---

### 4.2. Получение автоплатежа по ID

```
GET /api/v1/auto-payments/{id}
```

**Параметры пути:**

| Параметр | Тип     | Описание              |
|----------|---------|-----------------------|
| `id`     | UUID    | Идентификатор автоплатежа |

**Успешный ответ — `200 OK`:**

```json
{
  "id": "550e8400-e29b-41d4-a716-446655440000",
  "name": "Оплата подписки",
  "description": "Ежемесячная оплата облачного хранилища",
  "amount": 299.99,
  "currency": "RUB",
  "period": "CUSTOM",
  "customIntervalSeconds": 86400,
  "status": "ACTIVE",
  "lastExecutedAt": null,
  "nextExecutionAt": "2026-12-15T00:00:00",
  "createdAt": "2026-12-14T12:00:00",
  "updatedAt": "2026-12-14T12:00:00"
}
```

**Ошибки:**

| Код | Условие                  |
|-----|--------------------------|
| 404 | Автопл��тёж не найден     |
| 400 | Неверный формат `id`     |

---

### 4.3. Получение списка автоплатежей

```
GET /api/v1/auto-payments
```

**Query-параметры:**

| Параметр    | Тип       | Обязательно | Описание                                       |
|-------------|-----------|-------------|------------------------------------------------|
| `status`    | `String`  | Нет         | Фильтр по статусу (`ACTIVE`, `PAUSED`, `COMPLETED`, `FAILED`) |
| `period`    | `String`  | Нет         | Фильтр по периодичности (`DAY`, `WEEK`, `MONTH`, `YEAR`, `CUSTOM`) |
| `page`      | `Integer` | Нет         | Номер страницы (по умолчанию: 0)               |
| `size`      | `Integer` | Нет         | Размер страницы (по умолчанию: 20, макс.: 100) |
| `sort`      | `String`  | Нет         | Сортировка: `field:ASC` или `field:DESC`       |

**Успешный ответ — `200 OK`:**

```json
{
  "content": [
    {
      "id": "550e8400-e29b-41d4-a716-446655440000",
      "name": "Оплата подписки",
      "amount": 299.99,
      "currency": "RUB",
      "period": "CUSTOM",
      "customIntervalSeconds": 86400,
      "status": "ACTIVE",
      "nextExecutionAt": "2026-01-15T10:00:00",
      "createdAt": "2026-12-14T12:00:00"
    }
  ],
  "page": {
    "number": 0,
    "size": 20,
    "totalElements": 1,
    "totalPages": 1
  }
}
```

**Ошибки:**

| Код | Условие                          |
|-----|----------------------------------|
| 400 | Неверное значение `page` (< 0)   |
| 400 | Неверное значение `size` (< 1 или > 100) |
| 400 | Неверный формат `sort`           |

---

### 4.4. Обновление автоплатежа

```
PUT /api/v1/auto-payments/{id}
```

**Тело запроса (AutoPaymentUpdateRequest):**

| Поле               | Тип              | Обязательно | Описание                                        |
|--------------------|------------------|-------------|-------------------------------------------------|
| `name`             | `String`         | Нет         | Новое название                                  |
| `description`      | `String`         | Нет         | Новое описание                                  |
| `amount`           | `BigDecimal`     | Нет         | Новая сумма                                     |
| `currency`         | `String`         | Нет         | Новая валюта                                    |
| `period`              | `Enum`           | Нет         | Новая периодичность                             |
| `customIntervalSeconds` | `Long`         | Зависит     | Интервал в секундах (для `CUSTOM`)             |

> Поля обновляются только если переданы (`null` = не обновлять). Условия обязательности аналогичны созданию.

**Успешный ответ — `200 OK`:**

```json
{
  "id": "550e8400-e29b-41d4-a716-446655440000",
  "name": "Обновлённая подписка",
  "description": "Ежемесячная оплата облачного хранилища",
  "amount": 499.99,
  "currency": "RUB",
  "period": "CUSTOM",
  "customIntervalSeconds": 120,
  "status": "ACTIVE",
  "lastExecutedAt": null,
  "nextExecutionAt": "2026-01-15T10:00:00",
  "createdAt": "2026-12-14T12:00:00",
  "updatedAt": "2026-12-14T12:30:00"
}
```

**Ошибки:**

| Код | Условие                           |
|-----|-----------------------------------|
| 400 | Неверный формат тела запроса      |
| 404 | Автоплатёж не найден              |
| 422 | Ошибка валидации                  |
| 409 | Попытка изменить `period` у `COMPLETED` автоплатежа |

---

### 4.5. Удаление автоплатежа

```
DELETE /api/v1/auto-payments/{id}
```

**Параметры пути:**

| Параметр | Тип  | Описание              |
|----------|------|-----------------------|
| `id`     | UUID | Идентификатор автоплатежа |

**Успешный ответ — `204 No Content`** (пустое тело).

**Ошибки:**

| Код | Условие                              |
|-----|--------------------------------------|
| 404 | Автоплатёж не найден                 |
| 409 | Попытка удалить `ACTIVE` автоплатёж  |

---

### 4.6. Изменение статуса автоплатежа

```
PATCH /api/v1/auto-payments/{id}/status
```

**Тело запроса (StatusUpdateRequest):**

| Поле     | Тип    | Обязательно | Описание                     |
|----------|--------|-------------|------------------------------|
| `status` | `Enum` | Да          | Новый статус (`PAUSED`, `ACTIVE`) |

> Разрешённые переходы:
> - `ACTIVE` → `PAUSED`
> - `PAUSED` → `ACTIVE`
> - `FAILED` → `ACTIVE` (повторная активация после исправления)

**Успешный ответ — `200 OK`:**

```json
{
  "id": "550e8400-e29b-41d4-a716-446655440000",
  "status": "PAUSED",
  "updatedAt": "2026-12-14T13:00:00"
}
```

**Ошибки:**

| Код | Условие                                 |
|-----|-----------------------------------------|
| 400 | Неверный формат тела запроса            |
| 404 | Автоплатёж не найден                    |
| 422 | Недопустимый переход статуса            |

---

### 4.7. Получение операций автоплатежа

```
GET /api/v1/auto-payments/{id}/operations
```

**Параметры пути:**

| Параметр | Тип  | Описание              |
|----------|------|-----------------------|
| `id`     | UUID | Идентификатор автоплатежа |

**Query-параметры:**

| Параметр  | Тип       | Обязательно | Описание                                       |
|-----------|-----------|-------------|------------------------------------------------|
| `status`  | `String`  | Нет         | Фильтр по статусу (`PENDING`, `SUCCESS`, `FAILED`) |
| `page`    | `Integer` | Нет         | Номер страницы (по умолчанию: 0)               |
| `size`    | `Integer` | Нет         | Размер страницы (по умолчанию: 20, макс.: 100) |

**Успешный ответ — `200 OK`:**

```json
{
  "content": [
    {
      "id": "660e8400-e29b-41d4-a716-446655440001",
      "autoPaymentId": "550e8400-e29b-41d4-a716-446655440000",
      "amount": 299.99,
      "currency": "RUB",
      "status": "SUCCESS",
      "executedAt": "2026-12-14T10:00:00",
      "errorMessage": null,
      "createdAt": "2026-12-14T10:00:00"
    }
  ],
  "page": {
    "number": 0,
    "size": 20,
    "totalElements": 1,
    "totalPages": 1
  }
}
```

**Ошибки:**

| Код | Условие                  |
|-----|--------------------------|
| 404 | Автоплатёж не найден     |
| 400 | Неверные параметры пагинации |

---

### 4.8. Получение операции по ID

```
GET /api/v1/operations/{id}
```

**Параметры пути:**

| Параметр | Тип  | Описание           |
|----------|------|--------------------|
| `id`     | UUID | Идентификатор операции |

**Успешный ответ — `200 OK`:**

```json
{
  "id": "660e8400-e29b-41d4-a716-446655440001",
  "autoPaymentId": "550e8400-e29b-41d4-a716-446655440000",
  "amount": 299.99,
  "currency": "RUB",
  "status": "SUCCESS",
  "executedAt": "2026-12-14T10:00:00",
  "errorMessage": null,
  "createdAt": "2026-12-14T10:00:00"
}
```

**Ошибки:**

| Код | Условие                |
|-----|------------------------|
| 404 | Операция не найдена    |
| 400 | Неверный формат `id`   |

---

### Теория (roadmap)

- [X] Rate limiting и throttling
- [X] Backward compatibility strategies

## 5. Ограничения

| Ограничение            | Значение                                    |
|------------------------|---------------------------------------------|
| Максимальный размер тела | 16 KB                                      |
| Максимальный размер страницы | 100 записей                              |
| Допустимые валюты      | ISO 4217 (`RUB`, `USD`, `EUR`) |
| Минимальная сумма      | 0.01                                        |
| TTL UUID               | UUID v4                                     |
| Кодировка JSON         | UTF-8                                       |

---

### Теория (roadmap)

- [X] HTTP status codes: 2xx, 3xx, 4xx, 5xx (справочно)

## 6. HTTP-статусы (сводка)

| Код   | Значение                        |
|-------|---------------------------------|
| 200   | OK — запрос выполнен успешно    |
| 201   | Created — ресурс создан         |
| 204   | No Content — ресурс удалён      |
| 400   | Bad Request — неверный формат   |
| 404   | Not Found — ресурс не найден    |
| 409   | Conflict — конфликт состояний   |
| 422   | Unprocessable Entity — ошибка валидации |
| 500   | Internal Server Error           |

---

### Теория (roadmap)

- [ ] (нет специальных тем, это справочная информация)

## 7. Enum-значения

### Period

`DAY`, `WEEK`, `MONTH`, `YEAR`, `CUSTOM`

### AutoPaymentStatus

`ACTIVE`, `PAUSED`, `COMPLETED`, `FAILED`

### OperationStatus

`PENDING`, `SUCCESS`, `FAILED`
