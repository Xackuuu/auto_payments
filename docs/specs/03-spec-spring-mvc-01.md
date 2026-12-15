# Спецификация REST API — Spring MVC

## 1. Общие сведения

### Теория (roadmap)

- [ ] DispatcherServlet — центральный сервлет
- [ ] REST API best practices (status codes, HATEOAS)

| Параметр         | Значение                                                        |
|------------------|-----------------------------------------------------------------|
| Тема             | Spring MVC                                                      |
| Подтемы roadmap  | DispatcherServlet, @RestController, @GetMapping/@PostMapping, @RequestBody/@ResponseBody, @PathVariable/@RequestParam, Validation, Exception handling, CORS, Content negotiation, HTTP message converters, Filter/Interceptor |
| Уровень          | Senior Java — глубокое понимание MVC-конвейера                  |

---

## 2. DispatcherServlet — конвейер обработки запроса

### 2.1. Flow обработки HTTP-запроса

```
HTTP Request
    ↓
DispatcherServlet (центральный сервлет)
    ↓
HandlerMapping → AutoPaymentController
    ↓
HandlerAdapter → @RestController method
    ↓
HttpMessageConverter (Jackson) → deserialization JSON → DTO
    ↓
Service layer (DI)
    ↓
HttpMessageConverter (Jackson) → serialization DTO → JSON
    ↓
HTTP Response
```

### 2.2. Компоненты конвейера

| Компонент              | Роль                                                    |
|------------------------|---------------------------------------------------------|
| `DispatcherServlet`    | Front Controller, маршрутизация запросов                |
| `HandlerMapping`       | Определение контроллера для URL                         |
| `HandlerAdapter`       | Вызов метода контроллера                                |
| `HttpMessageConverter` | Сериализация/десериализация JSON (Jackson)              |
| `HandlerExceptionResolver` | Глобальная обработка ошибок (@ControllerAdvice)     |
| `LocaleResolver`       | Определение локали (Content negotiation)                |
| `ThemeResolver`        | Темы оформления (не используется)                       |

---

### Теория (roadmap)

- [ ] DispatcherServlet — центральный сервлет (глубоко)
- [ ] Filter, Interceptor, HandlerMapping

## 3. Контроллеры

### 3.1. AutoPaymentController

**Аннотация:** `@RestController` + `@RequestMapping("/api/v1/auto-payments")`

**Зависимости (Constructor DI):**

| Зависимость            | Тип                        | Описание                                      |
|------------------------|----------------------------|-----------------------------------------------|
| `autoPaymentService`   | `AutoPaymentService`       | Сервис автоплатежей                           |
| `exceptionHandler`     | `AutoPaymentExceptionHandler` | Обработчик ошибок (для тестирования)     |

---

### Теория (roadmap)

- [ ] Controller methods: @GetMapping, @PostMapping, etc.
- [ ] @RequestBody, @ResponseBody, @PathVariable, @RequestParam

## 4. Эндпоинты

### 4.1. Создание автоплатежа

```
POST /api/v1/auto-payments
```

**Headers запроса:**

| Header             | Значение              | Обязательно | Описание                          |
|--------------------|-----------------------|-------------|-----------------------------------|
| `Content-Type`     | `application/json`    | Да          | Формат тела запроса               |
| `Accept`           | `application/json`    | Да          | Ожидаемый формат ответа           |

**Тело запроса (AutoPaymentCreateRequest):**

| Поле               | Тип              | Обязательно | Ограничения                                   |
|--------------------|------------------|-------------|-----------------------------------------------|
| `name`             | `String`         | Да          | @NotBlank, @Size(1, 255)                      |
| `description`      | `String`         | Нет         | @Size(max = 1000)                             |
| `amount`           | `BigDecimal`     | Да          | @NotNull, @DecimalMin("0.01")                 |
| `currency`         | `String`         | Да          | @NotBlank, @Pattern("^[A-Z]{3}$")             |
| `period`           | `String`         | Да          | @Enumerated (MINUTE/HOUR/WEEK/MONTH/YEAR)     |
| `secondOfMinute`   | `Integer`        | Зависит     | @Min(0), @Max(59)                             |
| `minuteOfHour`     | `Integer`        | Зависит     | @Min(0), @Max(59)                             |
| `dayOfWeek`        | `String`         | Зависит     | @Enumerated (MONDAY–SUNDAY)                   |
| `hourOfDay`        | `Integer`        | Зависит     | @Min(0), @Max(23)                             |
| `dayOfMonth`       | `Integer`        | Зависит     | @Min(1), @Max(31)                             |
| `month`            | `String`         | Зависит     | @Enumerated (JANUARY–DECEMBER)                |

**Условия обязательности полей:**

| `period`  | Обязательные поля                                      |
|-----------|--------------------------------------------------------|
| `MINUTE`  | `secondOfMinute`                                       |
| `HOUR`    | `minuteOfHour`                                         |
| `WEEK`    | `dayOfWeek`, `hourOfDay`                               |
| `MONTH`   | `dayOfMonth`, `hourOfDay`                              |
| `YEAR`    | `dayOfMonth`, `month`, `hourOfDay`                     |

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

**Headers ответа:**

| Header             | Значение                                     |
|--------------------|----------------------------------------------|
| `Location`         | `/api/v1/auto-payments/550e8400-...`         |
| `Content-Type`     | `application/json`                           |

**Ошибки:**

| Код | Условие                                                |
|-----|--------------------------------------------------------|
| 400 | Неверный формат тела запроса (JSON parse error)        |
| 422 | Ошибка валидации (Bean Validation)                     |
| 415 | Unsupported Media Type (неверный Content-Type)         |

---

### 4.2. Получение автоплатежа по ID

```
GET /api/v1/auto-payments/{id}
```

**Path-параметр:**

| Параметр | Тип    | Описание              |
|----------|--------|-----------------------|
| `id`     | UUID   | Идентификатор автоплатежа |

**Headers запроса:**

| Header     | Значение           | Обязательно |
|------------|--------------------|-------------|
| `Accept`   | `application/json` | Да          |

**Ответ — `200 OK`:**

```json
{
  "id": "550e8400-e29b-41d4-a716-446655440000",
  "name": "Оплата подписки",
  "amount": 299.99,
  "currency": "RUB",
  "period": "MONTH",
  "status": "ACTIVE",
  "nextExecutionAt": "2026-01-15T10:00:00",
  "createdAt": "2026-12-14T12:00:00"
}
```

**Headers ответа:**

| Header             | Значение                                     |
|--------------------|----------------------------------------------|
| `Content-Type`     | `application/json`                           |
| `ETag`             | `"abc123"` (для кэширования)                 |

**Ошибки:**

| Код | Условие                  |
|-----|--------------------------|
| 404 | Автоплатёж не найден     |
| 400 | Неверный формат `id`     |
| 406 | Not Acceptable (неподдерживаемый Accept) |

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

**Headers запроса:**

| Header     | Значение           | Обязательно |
|------------|--------------------|-------------|
| `Accept`   | `application/json` | Да          |

**Ответ — `200 OK`:**

```json
{
  "content": [
    {
      "id": "550e8400-e29b-41d4-a716-446655440000",
      "name": "Оплата подписки",
      "amount": 299.99,
      "currency": "RUB",
      "period": "MONTH",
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

**Headers ответа:**

| Header             | Значение                                     |
|--------------------|----------------------------------------------|
| `Content-Type`     | `application/json`                           |
| `X-Total-Count`    | `1`                                          |
| `Link`             | `<...; rel="next">` (HATEOAS)                |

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

| Поле               | Тип              | Обязательно | Ограничения                                   |
|--------------------|------------------|-------------|-----------------------------------------------|
| `name`             | `String`         | Нет         | @Size(1, 255)                                 |
| `description`      | `String`         | Нет         | @Size(max = 1000)                             |
| `amount`           | `BigDecimal`     | Нет         | @DecimalMin("0.01")                           |
| `currency`         | `String`         | Нет         | @Pattern("^[A-Z]{3}$")                        |
| `period`           | `Enum`           | Нет         | MINUTE/HOUR/WEEK/MONTH/YEAR                   |
| `secondOfMinute`   | `Integer`        | Зависит     | @Min(0), @Max(59)                             |
| `minuteOfHour`     | `Integer`        | Зависит     | @Min(0), @Max(59)                             |
| `dayOfWeek`        | `Enum`           | Зависит     | MONDAY–SUNDAY                                 |
| `hourOfDay`        | `Integer`        | Зависит     | @Min(0), @Max(23)                             |
| `dayOfMonth`       | `Integer`        | Зависит     | @Min(1), @Max(31)                             |
| `month`            | `Enum`           | Зависит     | JANUARY–DECEMBER                              |

> Поля обновляются только если переданы (`null` = не обновлять).

**Ответ — `200 OK`:**

```json
{
  "id": "550e8400-e29b-41d4-a716-446655440000",
  "name": "Обновлённая подписка",
  "amount": 499.99,
  "currency": "RUB",
  "period": "MONTH",
  "status": "ACTIVE",
  "updatedAt": "2026-12-14T12:30:00"
}
```

**Ошибки:**

| Код | Условие                           |
|-----|-----------------------------------|
| 400 | Неверный формат тела запроса      |
| 404 | Автоплатёж не найден              |
| 422 | Ошибка валидации                  |
| 409 | Попытка изменить `period` у `COMPLETED` |

---

### 4.5. Удаление автоплатежа

```
DELETE /api/v1/auto-payments/{id}
```

**Ответ — `204 No Content`** (пустое тело, нет Content-Type)

**Ошибки:**

| Код | Условие                              |
|-----|--------------------------------------|
| 404 | Автоплатёж не найден                 |
| 409 | Попытка удалить `ACTIVE` автоплатёж  |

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

**Ответ — `200 OK`:**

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

### Теория (roadmap)

- [ ] Validation: @Valid, Bean Validation (Hibernate Validator)

## 5. Валидация (Bean Validation / Hibernate Validator)

### 5.1. Аннотации валидации

| Аннотация            | Где применяется                       | Описание                              |
|----------------------|---------------------------------------|---------------------------------------|
| `@NotBlank`          | `name`, `currency`                    | Строка не пустая и не из пробелов     |
| `@NotNull`           | `amount`, `currency`, `period`        | Не null                               |
| `@Size(min=1, max=255)` | `name`                           | Длина строки                          |
| `@DecimalMin("0.01")`| `amount`                              | Минимальное значение                  |
| `@Pattern("^[A-Z]{3}$")` | `currency`                        | ISO 4217 формат                       |
| `@Min(0)`, `@Max(59)`| `secondOfMinute`, `minuteOfHour`      | Диапазон значений                     |
| `@Valid`             | В теле запроса                        | Рекурсивная валидация вложенных объектов |

### 5.2. Custom Validator

**AutoPaymentPeriodValidator** — проверка обязательности полей в зависимости от `period`:

```
IF period == MINUTE THEN secondOfMinute MUST NOT BE NULL
IF period == HOUR THEN minuteOfHour MUST NOT BE NULL
IF period == WEEK THEN dayOfWeek AND hourOfDay MUST NOT BE NULL
IF period == MONTH THEN dayOfMonth AND hourOfDay MUST NOT BE NULL
IF period == YEAR THEN dayOfMonth AND month AND hourOfDay MUST NOT BE NULL
```

---

### Теория (roadmap)

- [ ] Global exception handling patterns
- [ ] Exception handling: @ControllerAdvice, @ExceptionHandler

## 6. Global Exception Handling

### 6.1. @ControllerAdvice + @ExceptionHandler

| Исключение                     | HTTP Status | Описание                              |
|--------------------------------|-------------|---------------------------------------|
| `MethodArgumentNotValidException` | 422       | Ошибка валидации Bean Validation      |
| `HttpMessageNotReadableException` | 400       | Неверный JSON формат                  |
| `HttpRequestMethodNotSupportedException` | 405 | Неверный HTTP метод                  |
| `HttpMediaTypeNotSupportedException` | 415   | Неверный Content-Type                 |
| `HttpMediaTypeNotAcceptableException` | 406   | Неверный Accept                       |
| `ResourceNotFoundException`    | 404         | Ресурс не найден                      |
| `ConflictException`            | 409         | Конфликт состояний                    |
| `InvalidStatusTransitionException` | 422    | Недопустимый переход статуса          |
| `RuntimeException`             | 500         | Неожиданная ошибка                    |

### 6.2. Формат ответа на ошибку (RFC 7807 Problem Details)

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
    }
  ]
}
```

---

### Теория (roadmap)

- [ ] CORS configuration

## 7. CORS Configuration

### 7.1. Настройка CORS

| Параметр         | Значение                                    |
|------------------|---------------------------------------------|
| `allowedOrigins` | `http://localhost:3000` (dev), `*` (prod)  |
| `allowedMethods` | `GET`, `POST`, `PUT`, `PATCH`, `DELETE`    |
| `allowedHeaders` | `*`                                        |
| `maxAge`         | 3600 (секунды)                             |

### 7.2. Preflight запрос

```
OPTIONS /api/v1/auto-payments
Access-Control-Request-Method: POST
Access-Control-Request-Headers: Content-Type

Response:
Access-Control-Allow-Origin: http://localhost:3000
Access-Control-Allow-Methods: POST, GET, PUT, PATCH, DELETE
Access-Control-Allow-Headers: Content-Type
Access-Control-Max-Age: 3600
```

---

### Теория (roadmap)

- [ ] Content negotiation
- [ ] HTTP message converters (Jackson, etc.)

## 8. Content Negotiation

### 8.1. Поддерживаемые форматы

| Header Accept         | Формат    | Поддержка |
|-----------------------|-----------|-----------|
| `application/json`    | JSON      | Да (основной) |
| `application/xml`     | XML       | Нет (не настроен) |
| `*/*`                 | Любой    | JSON (по умолчанию) |

### 8.2. HttpMessageConverter

| Converter            | MediaType           | Direction |
|----------------------|---------------------|-----------|
| `MappingJackson2HttpMessageConverter` | `application/json` | read + write |

---

### Теория (roadmap)

- [ ] Filter, Interceptor, HandlerMapping

## 9. Filter и Interceptor

### 9.1. Filter: RequestIdFilter

**Order:** 1

| Header              | Описание                              |
|---------------------|---------------------------------------|
| `X-Request-Id`      | UUID, генерируется для каждого запроса |
| `X-Response-Time`   | Время обработки в мс (в ответе)       |

### 9.2. Interceptor: LoggingInterceptor

| Метод                | Когда вызывается                       |
|----------------------|----------------------------------------|
| `preHandle`         | До вызова контроллера                  |
| `postHandle`        | После вызова контроллера, до рендеринга |
| `afterCompletion`   | После завершения запроса               |

---

### Теория (roadmap)

- [ ] HTTP methods: GET, POST, PUT, PATCH, DELETE, HEAD, OPTIONS

## 10. HTTP Methods — сводка

| Метод     | Idempotent | Safe | Описание                          |
|-----------|------------|------|-----------------------------------|
| `GET`     | Да         | Да   | Получение ресурса                 |
| `POST`    | Нет        | Нет  | Создание нового ресурса           |
| `PUT`     | Да         | Нет  | Полное обновление ресурса         |
| `PATCH`   | Нет        | Нет  | Частичное обновление              |
| `DELETE`  | Да         | Нет  | Удаление ресурса                  |

---

## 11. Ограничения

| Ограничение            | Значение                                    |
|------------------------|---------------------------------------------|
| Максимальный размер тела | 16 KB                                      |
| Максимальный размер страницы | 100 записей                              |
| Минимальная сумма      | 0.01                                        |
| Кодировка JSON         | UTF-8                                       |

---

### Теория (roadmap)

- [ ] HTTP status codes: 2xx, 3xx, 4xx, 5xx

## 12. HTTP-статусы (сводка)

| Код   | Значение                        |
|-------|---------------------------------|
| 200   | OK                              |
| 201   | Created                         |
| 204   | No Content                      |
| 400   | Bad Request                     |
| 404   | Not Found                       |
| 405   | Method Not Allowed              |
| 406   | Not Acceptable                  |
| 409   | Conflict                        |
| 415   | Unsupported Media Type          |
| 422   | Unprocessable Entity            |
| 500   | Internal Server Error           |
