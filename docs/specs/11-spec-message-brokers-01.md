# Спецификация REST API — Message Brokers (RabbitMQ)

## Структура файлов проекта

```
com.auto_payments
├── config/
│   ├── RabbitMQConfig.java            — Exchange, Queue, Binding beans
│   └── RabbitMQConfirmConfig.java     — RabbitTemplate, confirm callbacks
├── messaging/
│   ├── AutoPaymentEvent.java          — Event DTO
│   ├── AutoPaymentEventPublisher.java — Spring AMQP publisher
│   ├── AutoPaymentEventListener.java  — @RabbitListener
│   └── DeadLetterHandler.java         — Обработка DLQ
├── outbox/
│   ├── OutboxEvent.java               — @Entity outbox table
│   ├── OutboxEventRepository.java     — JpaRepository
│   └── OutboxPollingService.java      — Polling outbox → RabbitMQ
├── model/
│   ├── AutoPayment.java
│   └── Operation.java
├── repository/
│   ├── AutoPaymentRepository.java
│   └── OutboxEventRepository.java
├── service/
│   ├── AutoPaymentService.java        — Publish events
│   └── PaymentExecutionService.java
├── controller/
│   ├── AutoPaymentController.java
│   └── OutboxController.java          — /api/v1/outbox/*
├── dto/
│   ├── AutoPaymentEvent.java          — Event format
│   └── OutboxEventDTO.java            — Outbox DTO
└── AutoPaymentsApplication.java
```

## 1. Общие сведения

| Параметр         | Значение                                                        |
|------------------|-----------------------------------------------------------------|
| Тема             | Message Brokers — RabbitMQ                                      |
| Подтемы roadmap  | Exchange types, Queues, bindings, routing keys, Spring AMQP, Publisher confirms, Message persistence, Dead letter queues, Event-driven architecture, Outbox pattern |
| Уровень          | Senior Java — асинхронная коммуникация                          |

---

### Теория (roadmap)

- [ ] Queues, bindings, routing keys
- [ ] Exchange types: direct, fanout, topic, headers

## 2. RabbitMQ Architecture

### 2.1. Components

```
Producer → Exchange → Queue → Consumer
```

| Component    | Описание                                      |
|--------------|-----------------------------------------------|
| `Producer`   | Отправитель сообщений                         |
| `Exchange`   | Маршрутизатор, принимает сообщения от producers |
| `Queue`      | Буфер для хранения сообщений                  |
| `Consumer`   | Получатель сообщений                          |
| `Binding`    | Правило маршрутизации между Exchange и Queue  |
| `Routing Key`| Ключ маршрутизации для выбора Queue           |

### 2.2. Exchange Types

| Type       | Поведение                                         |
|------------|---------------------------------------------------|
| `direct`   | Route to queue where binding key exactly matches  |
| `fanout`   | Broadcast to all bound queues                     |
| `topic`    | Route based on wildcard matching (pattern matching) |
| `headers`  | Route based on message headers                    |

**Для автоплатежей используем `direct` и `topic`.**

---

### Теория (roadmap)

- [ ] Spring AMQP integration (@RabbitListener, AmqpTemplate)
- [ ] Message persistence и durability — durable exchange, durable queue

## 3. RabbitMQ Configuration

### 3.1. Exchange, Queue, Binding

| Component          | Name                              | Type      | Durable | Auto-delete |
|--------------------|-----------------------------------|-----------|---------|-------------|
| `exchange`         | `auto-payments`                   | `topic`   | Да      | Нет         |
| `queue`            | `auto-payments.created`           | —         | Да      | Нет         |
| `queue`            | `auto-payments.deleted`           | —         | Да      | Нет         |
| `queue`            | `auto-payments.status-changed`    | —         | Да      | Нет         |
| `queue`            | `auto-payments.executed`          | —         | Да      | Нет         |
| `queue`            | `auto-payments.dlq`               | —         | Да      | Нет         |
| `binding`          | `auto-payments.created` → queue   | `payment.created` | — | — |
| `binding`          | `auto-payments.deleted` → queue   | `payment.deleted` | — | — |
| `binding`          | `auto-payments.status-changed` → queue | `payment.status.#` | — | — |
| `binding`          | `auto-payments.executed` → queue  | `payment.executed` | — | — |
| `binding`          | `auto-payments.#` → DLQ           | `payment.#` | — | — |

---

### 3.2. RabbitMQ Configuration

**Таз на `RabbitMQConfig`:**

**Класс:** `RabbitMQConfig`
**Пакет:** `com.auto_payments.config`
**Аннотации:** `@Configuration`

**Статические константы:**

| Константа | Значение |
|-----------|----------|
| `EXCHANGE_NAME` | `"auto-payments"` |
| `QUEUE_CREATED` | `"auto-payments.created"` |
| `QUEUE_DELETED` | `"auto-payments.deleted"` |
| `QUEUE_STATUS_CHANGED` | `"auto-payments.status-changed"` |
| `QUEUE_EXECUTED` | `"auto-payments.executed"` |
| `QUEUE_DLQ` | `"auto-payments.dlq"` |

**Методы (возвращают Spring AMQP beans):**

| Метод | Возвращает | Описание |
|-------|-----------|----------|
| `exchange()` | `TopicExchange` | Exchange `auto-payments`, durable=true |
| `queueCreated()` | `Queue` | Durable queue с DLX на `payment.failed` |
| `queueDeleted()` | `Queue` | Durable queue |
| `queueStatusChanged()` | `Queue` | Durable queue |
| `queueExecuted()` | `Queue` | Durable queue |
| `queueDlq()` | `Queue` | Durable DLQ |
| `bindingCreated()` | `Binding` | Queue created → exchange, routing key `payment.created` |
| `bindingDeleted()` | `Binding` | Queue deleted → exchange, routing key `payment.deleted` |
| `bindingStatusChanged()` | `Binding` | Queue status-changed → exchange, routing key `payment.status.#` |
| `bindingExecuted()` | `Binding` | Queue executed → exchange, routing key `payment.executed` |
| `bindingDlq()` | `Binding` | DLQ → exchange, routing key `payment.#` |

> **Задание:** Создать `RabbitMQConfig` с 1 Exchange, 5 Queue, 5 Binding beans.

---

### 3.3. RabbitMQConfirmConfig

**Таз на `RabbitMQConfirmConfig`:**

**Класс:** `RabbitMQConfirmConfig`
**Пакет:** `com.auto_payments.config`
**Аннотации:** `@Configuration`

**Метод:** `rabbitTemplate(ConnectionFactory connectionFactory)` → `RabbitTemplate`
**Принимает:** `ConnectionFactory`
**Возвращает:** `RabbitTemplate`
**Логика:** Настроить confirm и return callbacks:
- `setConfirmCallback` — логирование при nack
- `setMandatory(true)`
- `setReturnCallback` — логирование при returned message

> **Задание:** Создать `RabbitTemplate` с confirm/return callbacks.

---

### Теория (roadmap)

## 4. Message Format

### 4.1. AutoPaymentEvent

```json
{
  "eventType": "AUTO_PAYMENT_CREATED",
  "eventId": "evt-001",
  "timestamp": "2026-12-14T12:00:00Z",
  "payload": {
    "autoPaymentId": "550e8400-...",
    "name": "Оплата подписки",
    "amount": 299.99,
    "currency": "RUB",
    "period": "MONTH",
    "dayOfMonth": 15,
    "hourOfDay": 10
  },
  "metadata": {
    "correlationId": "corr-001",
    "source": "auto-payments-service",
    "version": "1.0"
  }
}
```

### 4.2. Event Types

| eventType                    | routingKey                    | Описание                              |
|------------------------------|-------------------------------|---------------------------------------|
| `AUTO_PAYMENT_CREATED`       | `payment.created`             | Новое создание                        |
| `AUTO_PAYMENT_DELETED`       | `payment.deleted`             | Удаление                              |
| `AUTO_PAYMENT_STATUS_CHANGED`| `payment.status.changed`      | Изменение статуса                     |
| `AUTO_PAYMENT_EXECUTED`      | `payment.executed`            | Выполнение                            |
| `AUTO_PAYMENT_EXECUTION_FAILED` | `payment.execution.failed` | Ошибка выполнения                     |

---

### Теория (roadmap)

- [ ] Spring AMQP integration (@RabbitListener, AmqpTemplate) (практика)
- [ ] Publisher confirms — как убедиться что сообщение дошло до broker

## 5. Publisher (Spring AMQP)

### 5.1. AutoPaymentEventPublisher

**Таз на `AutoPaymentEventPublisher`:**

**Класс:** `AutoPaymentEventPublisher`
**Пакет:** `com.auto_payments.messaging`
**Аннотация:** `@Service`
**Зависимости:** `RabbitTemplate` (или `AmqpTemplate`)

**Метод:** `publishAutoPaymentCreated(AutoPaymentEvent event)` → `void`
**Принимает:** `AutoPaymentEvent`
**Логика:** `amqpTemplate.convertAndSend(EXCHANGE_NAME, "payment.created", event)`

**Метод:** `publishAutoPaymentDeleted(AutoPaymentEvent event)` → `void`
**Принимает:** `AutoPaymentEvent`
**Логика:** `amqpTemplate.convertAndSend(EXCHANGE_NAME, "payment.deleted", event)`

**Метод:** `publishAutoPaymentStatusChanged(AutoPaymentEvent event)` → `void`
**Принимает:** `AutoPaymentEvent`
**Логика:** `amqpTemplate.convertAndSend(EXCHANGE_NAME, "payment.status.changed", event)`

**Метод:** `publishAutoPaymentExecuted(AutoPaymentEvent event)` → `void`
**Принимает:** `AutoPaymentEvent`
**Логика:** `amqpTemplate.convertAndSend(EXCHANGE_NAME, "payment.executed", event)`

> **Задание:** Создать `AutoPaymentEventPublisher` с 4 методами publish.

---

### 5.2. Publisher Confirms

**Таз на `RabbitMQConfirmConfig`:**

**Класс:** `RabbitMQConfirmConfig`
**Пакет:** `com.auto_payments.config`
**Аннотации:** `@Configuration`

**Метод:** `rabbitTemplate(ConnectionFactory connectionFactory)` → `RabbitTemplate`
**Принимает:** `ConnectionFactory`
**Возвращает:** `RabbitTemplate` с настроенными callbacks

**Callbacks:**

| Callback | Логика |
|----------|--------|
| `confirmCallback` | При nack — логировать ошибку |
| `returnCallback` | При returned message — логировать replyCode, exchange, routingKey |

**Параметры:** `setConfirmCallback()`, `setMandatory(true)`, `setReturnCallback()`

> **Задание:** Создать `RabbitTemplate` с confirm и return callbacks.

---

### 5.3. Message Persistence

| Параметр         | Значение          | Описание                                      |
|------------------|-------------------|-----------------------------------------------|
| `exchange.durable` | true            | Exchange survives broker restart              |
| `queue.durable`    | true            | Queue survives broker restart                 |
| `message.persistent` | true          | Message survives broker restart               |

> **Задание:** Все exchange, queue, binding настроить как durable.

---

### Теория (roadmap)

- [ ] Spring AMQP integration (@RabbitListener, AmqpTemplate) (consumer)
- [ ] Consumer prefetch и rate limiting — контроль скорости потребления

## 6. Consumer (@RabbitListener)

### 6.1. @RabbitListener — Consumer

**Таз на `AutoPaymentEventListener`:**

**Класс:** `AutoPaymentEventListener`
**Пакет:** `com.auto_payments.messaging`
**Аннотация:** `@Service`

**Метод 1:** `handleCreated(AutoPaymentEvent event)` → `void`
**Аннотация:** `@RabbitListener(queues = RabbitMQConfig.QUEUE_CREATED)`
**Принимает:** `AutoPaymentEvent`
**Логика:** Обработать событие создания автоплатежа.

**Метод 2:** `handleStatusChanged(AutoPaymentEvent event)` → `void`
**Аннотация:** `@RabbitListener(queues = RabbitMQConfig.QUEUE_STATUS_CHANGED)`
**Принимает:** `AutoPaymentEvent`
**Логика:** Обновить статус автоплатежа.

**Метод 3:** `handleExecuted(AutoPaymentEvent event)` → `void`
**Аннотация:** `@RabbitListener(queues = RabbitMQConfig.QUEUE_EXECUTED)`
**Принимает:** `AutoPaymentEvent`
**Логика:** Обновить статус операции.

**Метод 4:** `handleDeadLetter(AutoPaymentEvent event)` → `void`
**Аннотация:** `@RabbitListener(queues = RabbitMQConfig.QUEUE_DLQ)`
**Принимает:** `AutoPaymentEvent`
**Логика:** Логировать + создать задачу на ручной обзор.

---

### 6.2. Manual Acknowledgment

**Таз на метод с manual ack:**

**Метод:** `handleExecutedWithAck(AutoPaymentEvent event, Channel channel, @Header(AmqpHeaders.DELIVERY_TAG) long tag)` → `void`
**Аннотация:** `@RabbitListener(queues = RabbitMQConfig.QUEUE_EXECUTED, ackMode = "MANUAL")`
**Логика:**
1. `try { processEvent(event); channel.basicAck(tag, false); }`
2. `catch { channel.basicNack(tag, false, true); }` // requeue

> **Задание:** Создать listener с manual acknowledgment.

---

### 6.3. Consumer Prefetch

**Свойства в `application.yml`:**

| Свойство | Значение | Описание |
|----------|----------|----------|
| `spring.rabbitmq.listener.simple.prefetch` | 10 | Максимум 10 сообщений на consumer |
| `spring.rabbitmq.listener.simple.acknowledge-mode` | `manual` | Ручное подтверждение |
| `spring.rabbitmq.listener.simple.retry.enabled` | `true` | Retry включён |
| `spring.rabbitmq.listener.simple.retry.max-attempts` | 3 | Максимум попыток |
| `spring.rabbitmq.listener.simple.retry.initial-interval` | 1000ms | Начальная задержка |
| `spring.rabbitmq.listener.simple.retry.multiplier` | 2.0 | Множитель |
| `spring.rabbitmq.listener.simple.retry.max-interval` | 10000ms | Макс. задержка |

> **Задание:** Настроить prefetch и retry в `application.yml`.

---

### 6.4. DeadLetterHandler

**Таз на `DeadLetterHandler`:**

**Класс:** `DeadLetterHandler`
**Пакет:** `com.auto_payments.messaging`
**Аннотация:** `@Service`

**Метод:** `handleDeadLetter(AutoPaymentEvent event)` → `void`
**Принимает:** `AutoPaymentEvent`
**Логика:** Логировать событие → создать задачу на ручной обзор → отправить уведомление администратору.

> **Задание:** Создать обработчик DLQ.

---

### 6.5. OutboxEvent Entity

**Таз на `OutboxEvent`:**

**Класс:** `OutboxEvent`
**Пакет:** `com.auto_payments.outbox`
**Аннотации:** `@Entity`, `@Table(name = "outbox_events")`

**Поля:**

| Поле | Тип | Nullable | Описание |
|------|-----|----------|----------|
| `id` | `String` | Нет | UUID |
| `eventType` | `String` | Нет | Тип события |
| `payload` | `String` | Нет | JSON payload |
| `routingKey` | `String` | Нет | Routing key для RabbitMQ |
| `status` | `OutboxEventStatus` | Нет | Статус обработки |
| `createdAt` | `LocalDateTime` | Нет | Время создания |
| `processedAt` | `LocalDateTime` | Да | Время обработки |

**Константы:** `@Enumerated(EnumType.STRING)` для `status`

> **Задание:** Создать entity `OutboxEvent` с полями id, eventType, payload, routingKey, status, createdAt, processedAt.

---

### 6.6. OutboxEventRepository

**Таз на `OutboxEventRepository`:**

**Интерфейс:** `OutboxEventRepository`
**Пакет:** `com.auto_payments.outbox`
**Расширяет:** `JpaRepository<OutboxEvent, String>`

**Метод:** `findByStatusAndCreatedAtBefore(OutboxEventStatus status, LocalDateTime before)` → `List<OutboxEvent>`
**Принимает:** `OutboxEventStatus`, `LocalDateTime`
**Возвращает:** `List<OutboxEvent>`
**Логика:** Найти pending события до заданного времени для polling.

> **Задание:** Создать репозиторий для outbox events.

---

### 6.7. OutboxPollingService

**Таз на `OutboxPollingService`:**

**Класс:** `OutboxPollingService`
**Пакет:** `com.auto_payments.outbox`
**Аннотация:** `@Service`

**Метод:** `processPendingEvents()` → `void`
**Логика:** Найти pending events → для каждого отправить в RabbitMQ → обновить статус на SENT/FAILED.

> **Задание:** Создать polling-сервис для отправки outbox событий в RabbitMQ.

---

### Теория (roadmap)

- [ ] Message acknowledgment и dead letter queues

## 7. Dead Letter Queue

### 7.1. DLQ Configuration

| Параметр                        | Значение                          |
|---------------------------------|-----------------------------------|
| `x-dead-letter-exchange`        | `auto-payments`                   |
| `x-dead-letter-routing-key`     | `payment.failed`                  |

### 7.2. Flow при ошибке

```
Message → Queue (auto-payments.executed)
    ↓ (processing fails)
basicNack → DLQ (auto-payments.dlq)
    ↓
Manual review / reprocess
```

---

### Теория (roadmap)

- [ ] Outbox pattern

## 8. Outbox Pattern

### 8.1. Схема

```
┌──────────────┐     ┌──────────────┐     ┌──────────────┐
│  Business    │     │  Outbox      │     │  Polling     │
│  Transaction │     │  Table       │     │  Service     │
│              │     │              │     │              │
│  INSERT auto │────>│  INSERT event│────>│  Read & send │
│  Payment     │     │              │     │  to RabbitMQ │
└──────────────┘     └──────────────┘     └──────────────┘
```

### 8.2. OutboxEvent Entity

```java
@Entity
@Table(name = "outbox_events")
public class OutboxEvent {
    @Id
    private String id;

    private String eventType;
    private String payload;
    private String routingKey;

    @Enumerated(EnumType.STRING)
    private OutboxEventStatus status;

    private LocalDateTime createdAt;
    private LocalDateTime processedAt;
}
```

### 8.3. OutboxEventStatus

| Status       | Описание                                      |
|--------------|-----------------------------------------------|
| `PENDING`    | Ожидает отправки                              |
| `SENT`       | Отправлена в RabbitMQ                         |
| `FAILED`     | Ошибка отправки                               |
| `RETRYING`   | Повторная попытка                              |

---

### Теория (roadmap)

- [ ] Event sourcing
- [ ] Saga pattern (orchestration vs choreography)
- [ ] Pub/Sub vs Point-to-Point

## 9. Messaging Patterns

### 9.1. Pub/Sub vs Point-to-Point

| Pattern        | Описание                                      | Пример                                    |
|----------------|-----------------------------------------------|-------------------------------------------|
| `Pub/Sub`      | Один sender → multiple receivers              | Уведомления о статусе                     |
| `Point-to-Point`| Один sender → один receiver                 | Обработка платежа                         |

### 9.2. Event Sourcing

```
AutoPaymentCreatedEvent → AutoPaymentUpdatedEvent → AutoPaymentStatusChangedEvent
```

**Каждое изменение — событие в Event Store.**

### 9.3. Saga Pattern

```
Payment Created → Reserve Funds → Execute Payment → Confirm Payment
                                           ↓ (failure)
                                      → Refund Funds → Cancel Payment
```

---

### Теория (roadmap)

- [ ] Message persistence и durability — durable exchange, durable queue (продолжение)

## 10. Ограничения

| Ограничение            | Значение                                    |
|------------------------|---------------------------------------------|
| Prefetch               | 10 messages per consumer                    |
| Max retry attempts     | 3                                           |
| Retry interval         | 1s → 2s → 4s (exponential backoff)         |
| Message TTL            | 24 hours                                    |
| DLQ                    | Перезапись после manual review              |

---

### Теория (roadmap)

## 11. HTTP-статусы (сводка)

| Код   | Значение                        |
|-------|---------------------------------|
| 200   | OK                              |
| 201   | Created                         |
| 204   | No Content                      |
| 400   | Bad Request                     |
| 404   | Not Found                       |
| 409   | Conflict                        |
| 422   | Unprocessable Entity            |
| 500   | Internal Server Error           |
