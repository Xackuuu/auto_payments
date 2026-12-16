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

### 3.2. Configuration

```java
@Configuration
public class RabbitMQConfig {
    public static final String EXCHANGE_NAME = "auto-payments";
    public static final String QUEUE_CREATED = "auto-payments.created";
    public static final String QUEUE_DELETED = "auto-payments.deleted";
    public static final String QUEUE_STATUS_CHANGED = "auto-payments.status-changed";
    public static final String QUEUE_EXECUTED = "auto-payments.executed";
    public static final String QUEUE_DLQ = "auto-payments.dlq";

    @Bean
    public TopicExchange exchange() {
        return new TopicExchange(EXCHANGE_NAME, true, false);
    }

    @Bean
    public Queue queueCreated() {
        return QueueBuilder.durable(QUEUE_CREATED)
            .withArgument("x-dead-letter-exchange", EXCHANGE_NAME)
            .withArgument("x-dead-letter-routing-key", "payment.failed")
            .build();
    }

    @Bean
    public Queue queueDeleted() {
        return QueueBuilder.durable(QUEUE_DELETED).build();
    }

    @Bean
    public Queue queueStatusChanged() {
        return QueueBuilder.durable(QUEUE_STATUS_CHANGED).build();
    }

    @Bean
    public Queue queueExecuted() {
        return QueueBuilder.durable(QUEUE_EXECUTED).build();
    }

    @Bean
    public Queue queueDlq() {
        return QueueBuilder.durable(QUEUE_DLQ).build();
    }

    @Bean
    public Binding bindingCreated() {
        return BindingBuilder.bind(queueCreated()).to(exchange()).with("payment.created");
    }

    @Bean
    public Binding bindingDeleted() {
        return BindingBuilder.bind(queueDeleted()).to(exchange()).with("payment.deleted");
    }

    @Bean
    public Binding bindingStatusChanged() {
        return BindingBuilder.bind(queueStatusChanged()).to(exchange()).with("payment.status.#");
    }

    @Bean
    public Binding bindingExecuted() {
        return BindingBuilder.bind(queueExecuted()).to(exchange()).with("payment.executed");
    }

    @Bean
    public Binding bindingDlq() {
        return BindingBuilder.bind(queueDlq()).to(exchange()).with("payment.#");
    }
}
```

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

```java
@Service
public class AutoPaymentEventPublisher {
    private final AmqpTemplate amqpTemplate;

    public void publishAutoPaymentCreated(AutoPaymentEvent event) {
        amqpTemplate.convertAndSend(
            RabbitMQConfig.EXCHANGE_NAME,
            "payment.created",
            event
        );
    }

    public void publishAutoPaymentStatusChanged(AutoPaymentEvent event) {
        amqpTemplate.convertAndSend(
            RabbitMQConfig.EXCHANGE_NAME,
            "payment.status.changed",
            event
        );
    }

    public void publishAutoPaymentExecuted(AutoPaymentEvent event) {
        amqpTemplate.convertAndSend(
            RabbitMQConfig.EXCHANGE_NAME,
            "payment.executed",
            event
        );
    }
}
```

### 5.2. Publisher Confirms

```java
@Configuration
public class RabbitMQConfirmConfig {
    @Bean
    public RabbitTemplate rabbitTemplate(ConnectionFactory connectionFactory) {
        RabbitTemplate template = new RabbitTemplate(connectionFactory);
        template.setConfirmCallback((correlation, ack, reason) -> {
            if (!ack) {
                log.error("Message not acknowledged: {}", reason);
            }
        });
        template.setMandatory(true);
        template.setReturnCallback((message, replyCode, replyText, exchange, routingKey) -> {
            log.error("Message returned: replyCode={}, exchange={}, routingKey={}",
                replyCode, exchange, routingKey);
        });
        return template;
    }
}
```

### 5.3. Message Persistence

| Параметр         | Значение          | Описание                                      |
|------------------|-------------------|-----------------------------------------------|
| `exchange.durable` | true            | Exchange survives broker restart              |
| `queue.durable`    | true            | Queue survives broker restart                 |
| `message.persistent` | true          | Message survives broker restart               |

---

### Теория (roadmap)

- [ ] Spring AMQP integration (@RabbitListener, AmqpTemplate) (consumer)
- [ ] Consumer prefetch и rate limiting — контроль скорости потребления

## 6. Consumer (@RabbitListener)

### 6.1. AutoPaymentEventListener

```java
@Service
@RabbitListener(queues = RabbitMQConfig.QUEUE_CREATED)
public class AutoPaymentEventListener {

    @RabbitListener(queues = RabbitMQConfig.QUEUE_STATUS_CHANGED)
    public void handleStatusChanged(AutoPaymentEvent event) {
        log.info("Received status change event: {}", event.getEventType());
        // process
    }

    @RabbitListener(queues = RabbitMQConfig.QUEUE_EXECUTED)
    public void handleExecuted(AutoPaymentEvent event) {
        log.info("Received execution event: {}", event.getEventType());
        // update operation status
    }

    @RabbitListener(queues = RabbitMQConfig.QUEUE_DLQ)
    public void handleDeadLetter(AutoPaymentEvent event) {
        log.error("Received dead letter event: {}", event.getEventType());
        // manual review / reprocess
    }
}
```

### 6.2. Acknowledgment

```java
@RabbitListener(queues = RabbitMQConfig.QUEUE_EXECUTED, ackMode = "MANUAL")
public void handleExecuted(AutoPaymentEvent event, Channel channel, @Header(AmqpHeaders.DELIVERY_TAG) long tag) {
    try {
        processEvent(event);
        channel.basicAck(tag, false);
    } catch (Exception e) {
        channel.basicNack(tag, false, true); // requeue
    }
}
```

### 6.3. Consumer Prefetch

```yaml
spring:
  rabbitmq:
    listener:
      simple:
        prefetch: 10          # Max 10 messages per consumer
        acknowledge-mode: manual
        retry:
          enabled: true
          max-attempts: 3
          initial-interval: 1000ms
          multiplier: 2.0
          max-interval: 10000ms
```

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
