# Спецификация REST API — NoSQL & Redis

## Структура файлов проекта

```
com.auto_payments
├── config/
│   ├── RedisConfig.java               — Lettuce, RedisConnectionFactory
│   ├── RedisCacheConfig.java          — CacheManager with TTL
│   └── RedisClusterConfig.java        — Redis Cluster configuration
├── redis/
│   ├── RedisTemplateConfig.java       — Custom serializers
│   ├── RedisTTLManager.java           — Управление TTL ключей
│   └── RedisKeyBuilder.java           — Генерация key patterns
├── cache/
│   ├── CacheService.java              — Abstraction over Redis/Caffeine
│   └── CacheKeys.java                 — Константы ключей
├── pubsub/
│   ├── RedisMessagePublisher.java     — PUBLISH messages
│   └── RedisMessageListener.java      — SUBSCRIBE channels
├── streams/
│   ├── RedisStreamService.java        — XADD, XREADGROUP
│   └── ConsumerGroupManager.java      — Consumer groups
├── nosql/
│   ├── MongoDBConfig.java             — MongoDB connection
│   └── MongoDBRepository.java         — MongoDB operations
├── model/
│   ├── AutoPayment.java
│   └── Operation.java
├── repository/
│   ├── AutoPaymentRepository.java
│   └── AutoPaymentMongoRepository.java — MongoDB
├── service/
│   ├── AutoPaymentService.java        — Redis caching
│   └── RedisEventService.java         — Pub/Sub events
├── controller/
│   ├── AutoPaymentController.java
│   └── RedisAdminController.java      — /api/v1/redis/*
├── dto/
│   ├── RedisKeyStats.java             — DTO статистики Redis
│   └── PubSubEvent.java               — DTO событий
└── AutoPaymentsApplication.java
```

## 1. Общие сведения

| Параметр         | Значение                                                        |
|------------------|-----------------------------------------------------------------|
| Тема             | NoSQL & Redis                                                   |
| Подтемы roadmap  | Redis data types, TTL, Pub/Sub, Streams, Persistence RDB/AOF, Clustering, Spring Data Redis, Lettuce vs Jedis, CAP theorem, MongoDB basics |
| Уровень          | Senior Java — NoSQL паттерны и Redis                            |

---

### Теория (roadmap)

- [ ] Redis: data types, persistence (RDB, AOF), pub/sub, clustering (data types практика)

## 2. Redis Data Types

### 2.1. String

**Когда использовать:** Простые значения, кэширование объектов, счётчики.

| Команда          | Описание                                      |
|------------------|-----------------------------------------------|
| `SET key value`  | Установить значение                           |
| `GET key`        | Получить значение                             |
| `INCR key`       | Инкремент                                     |
| `SETEX key ttl value` | Установить с TTL                        |
| `MSET k1 v1 k2 v2` | Мульти-установка                            |

**Примеры в auto-payments:**

```
SET autoPayment:{id} "{...JSON...}" EX 1800
SET rateLimit:{userId} 45 EX 60
SET counter:payments:today 1234
```

### 2.2. Hash

**Когда использовать:** Объекты с полями, частичное обновление.

| Команда          | Описание                                      |
|------------------|-----------------------------------------------|
| `HSET key field value` | Установить поле                       |
| `HGET key field` | Получить поле                                 |
| `HMSET key f1 v1 f2 v2` | Мульти-установка полей                  |
| `HGETALL key`    | Все поля                                      |
| `HDEL key field` | Удалить поле                                  |

**Примеры:**

```
HSET user:{id} username "john" email "john@example.com" role "USER"
HINCRBY user:{id} loginAttempts 1
```

### 2.3. List

**Когда использовать:** Ordered collection, notifications queue.

| Команда          | Описание                                      |
|------------------|-----------------------------------------------|
| `LPUSH key value`  | Добавить в начало                       |
| `RPUSH key value`  | Добавить в конец                      |
| `LPOP key`         | Удалить и вернуть из начала             |
| `RPOP key`         | Удалить и вернуть из конца              |
| `LRANGE key start stop` | Получить диапазон               |
| `LLEN key`         | Длина списка                          |

**Примеры:**

```
LPUSH notifications:{userId} "{...notification...}"
LRANGE notifications:{userId} 0 9  (last 10)
```

### 2.4. Set

**Когда использовать:** Unique collection, tags, active payments.

| Команда          | Описание                                      |
|------------------|-----------------------------------------------|
| `SADD key member`    | Добавить элемент                    |
| `SREM key member`    | Удалить элемент                     |
| `SMEMBERS key`       | Все элементы                        |
| `SISMEMBER key member` | Проверка наличия                |
| `SINTER key1 key2`   | Пересечение                         |
| `SUNION key1 key2`   | Объединение                         |

**Примеры:**

```
SADD activePayments "{id-1}" "{id-2}" "{id-3}"
SISMEMBER activePayments "{id-1}"  → true
```

### 2.5. Sorted Set

**Когда использовать:** Ordered unique collection, leaderboards, scheduled tasks.

| Команда          | Описание                                      |
|------------------|-----------------------------------------------|
| `ZADD key score member` | Добавить с score                |
| `ZINCRBY key increment member` | Инкремент score          |
| `ZRANGE key start stop` | Range по rank                   |
| `ZRANGEBYSCORE key min max` | Range по score            |
| `ZREM key member`  | Удалить элемент                             |

**Примеры:**

```
ZADD upcomingPayments 1734200400 "{id-1}" 1734286800 "{id-2}"
ZRANGEBYSCORE upcomingPayments now +inf  (upcoming)
```

---

### Теория (roadmap)

- [ ] Redis: data types, persistence (RDB, AOF), pub/sub, clustering (TTL практика)
- [ ] TTL — как работает expiration, почему важно устанавливать TTL для всех ключей

## 3. TTL (Time-To-Live)

### 3.1. TTL для ключей

| Key Pattern                    | TTL           | Обоснование                                   |
|--------------------------------|---------------|-----------------------------------------------|
| `autoPayment:{id}`             | 30 min        | Кэш автоплатежа                               |
| `operation:{id}`               | 5 min         | Кэш операции                                  |
| `rateLimit:{userId}`           | 1 min         | Rate limiting window                          |
| `session:{token}`              | 24 hours      | Session TTL                                   |
| `lock:{paymentId}`             | 30 sec        | Distributed lock                              |
| `counter:payments:today`       | 24 hours      | Daily counter                                 |

### 3.2. TTL Commands

```
SET key value EX seconds       # Установить с TTL (seconds)
SET key value PX milliseconds  # Установить с TTL (milliseconds)
TTL key                        # Оставшееся время (seconds)
PTTL key                       # Оставшееся время (milliseconds)
EXPIRE key seconds             # Установить TTL для существующего ключа
PEXPIRE key milliseconds       # Установить TTL в ms
```

### 3.3. Почему важно устанавливать TTL

| Проблема                     | Решение                                     |
|------------------------------|---------------------------------------------|
| Memory leak                  | TTL автоматически удаляет ключи             |
| Stale data                   | TTL заставляет перезагрузку данных           |
| Unbounded growth             | TTL предотвращает бесконечный рост           |

---

### Теория (roadmap)

- [ ] Redis: data types, persistence (RDB, AOF), pub/sub, clustering (Pub/Sub практика)

## 4. Redis Pub/Sub

### 4.1. Channels

| Channel                        | Описание                                      |
|--------------------------------|-----------------------------------------------|
| `auto-payment:created`         | Новое создание                                |
| `auto-payment:deleted`         | Удаление                                      |
| `auto-payment:status-changed`  | Изменение статуса                             |
| `auto-payment:executed`        | Выполнение                                    |

### 4.2. Publisher

```
PUBLISH auto-payment:created "{...event JSON...}"
```

### 4.3. Subscriber

```
SUBSCRIBE auto-payment:created auto-payment:status-changed
```

### 4.4. Pub/Sub limitations

| Ограничение                  | Описание                                      |
|------------------------------|-----------------------------------------------|
| No persistence               | Сообщения не сохраняются                      |
| Fire-and-forget              | Subscriber может пропустить сообщение          |
| No acknowledgments           | Нет подтверждения получения                   |
| Ephemeral                    | Subscriber должен быть online                 |

**Решение:** Redis Streams для reliable messaging.

---

### Теория (roadmap)

- [ ] Pub/Sub и Streams — асинхронная коммуникация

## 5. Redis Streams

### 5.1. Stream для event sourcing

```
XADD auto-payments:events * event_type "CREATED" payment_id "{id}" payload "{...}"
XADD auto-payments:events * event_type "STATUS_CHANGED" payment_id "{id}" new_status "PAUSED"
```

### 5.2. Consumer Groups

```
XGROUP CREATE auto-payments:events consumers $ MKSTREAM
XREADGROUP GROUP consumers consumer-1 COUNT 10 STREAMS auto-payments:events >
```

| Команда                  | Описание                                      |
|--------------------------|-----------------------------------------------|
| `XADD`                   | Добавить сообщение в stream                   |
| `XREADGROUP`             | Читать из stream для consumer group           |
| `XACK`                   | Подтвердить чтение                            |
| `XPENDING`               | Показать pending сообщения                    |
| `XCLAIM`                 | Переназначить pending сообщения                |

---

### Теория (roadmap)

- [ ] Persistence: RDB (snapshot) vs AOF (append-only) — разница, когда что выбирать

## 6. Persistence: RDB vs AOF

### 6.1. RDB (Snapshot)

| Параметр         | Значение          | Описание                                      |
|------------------|-------------------|-----------------------------------------------|
| `save 900 1`     | —                 | Snapshot каждые 900 сек при ≥1 изменении      |
| `save 300 10`    | —                 | Snapshot каждые 300 сек при ≥10 изменениях    |
| `save 60 10000`  | —                 | Snapshot каждые 60 сек при ≥10000 изменениях  |

**Плюсы:**
- Быстрый recovery
- Компактный файл
- Минимальное влияние на performance

**Минусы:**
- Потеря данных между snapshot'ами
- Fork может быть expensive

### 6.2. AOF (Append-Only File)

| Параметр         | Значение          | Описание                                      |
|------------------|-------------------|-----------------------------------------------|
| `appendonly yes` | —                 | Включить AOF                                  |
| `appendfsync everysec` | —             | Sync каждую секунду                           |
| `appendfsync always`   | —             | Sync после каждой команды                     |
| `appendfsync no`       | —             | OS decides                                    |

**Плюсы:**
- Минимальная потеря данных (1 сек при everysec)
- Лог всех операций

**Минусы:**
- Большой размер файла
- Медленнее RDB

### 6.3. Рекомендация

| Environment  | RDB  | AOF    | Обоснование                           |
|--------------|------|--------|---------------------------------------|
| Development  | Да   | Нет    | Быстро, данные не критичны           |
| Staging      | Да   | everysec | Баланс между performance и safety  |
| Production   | Да   | everysec | Рекомендовано для production     |

---

### Теория (roadmap)

- [ ] Clustering и репликация

## 7. Redis Clustering

### 7.1. Architecture

```
                    ┌─────────────┐
                    │  Client     │
                    └──────┬──────┘
                           │
              ┌────────────┼────────────┐
              │            │            │
        ┌─────┴─────┐ ┌───┴────┐ ┌────┴──────┐
        │ Node 1    │ │Node 2  │ │Node 3     │
        │ (master)  │ │(master)│ │(master)   │
        │ slots 0-5461│ │5462-10922│ │10923-16383│
        │             │ │        │ │          │
        │ (slave)     │ │(slave) │ │(slave)   │
        └─────────────┘ └────────┘ └──────────┘
```

### 7.2. Sharding

| Параметр         | Значение          | Описание                                      |
|------------------|-------------------|-----------------------------------------------|
| `slots`          | 16384             | Total hash slots                              |
| `replicas`       | 1                 | Replicas per master                           |
| `hash function`  | CRC16             | Hash key to slot                              |

### 7.3. Key Distribution

```
slot = CRC16(key) % 16384
```

---

### Теория (roadmap)

- [ ] Spring Data Redis — Lettuce vs Jedis, настройка CacheManager

## 8. Spring Data Redis

### 8.1. Lettuce vs Jedis

| Feature            | Lettuce (recommended) | Jedis              |
|--------------------|-----------------------|--------------------|
| Connection model   | Netty (async)         | Blocking           |
| Thread safety      | Yes (shared)          | No (per-thread)    |
| Connection pooling | Built-in              | External (commons) |
| Redis features     | All (Redis 7+)        | Most               |
| Reactive           | Yes (ReactiveRedisTemplate) | No            |

### 8.2. Configuration

```yaml
spring:
  data:
    redis:
      host: ${REDIS_HOST:localhost}
      port: ${REDIS_PORT:6379}
      password: ${REDIS_PASSWORD:}
      timeout: 3000ms
      lettuce:
        pool:
          max-active: 8
          max-idle: 8
          min-idle: 2
          max-wait: -1ms
        shutdown-timeout: 200ms
```

### 8.3. CacheManager

**Таз на RedisCacheConfig:**

**Класс:** `RedisCacheConfig`
**Пакет:** `com.auto_payments.config`
**Аннотации:** `@Configuration`

**Метод:** `cacheManager(RedisConnectionFactory connectionFactory)` → `CacheManager`
**Принимает:** `RedisConnectionFactory`
**Возвращает:** `RedisCacheManager`
**Логика:** Настроить CacheManager:
- Default TTL: 30 минут
- Сериализация: `GenericJackson2JsonRedisSerializer`
- Отключить кэширование null
- Отдельный кэш `operations` с TTL 5 минут

> **Задание:** Создать `RedisCacheManager` с TTL для разных кэшей.

---

### 8.4. RedisTemplateConfig

**Таз на `RedisTemplateConfig`:**

**Класс:** `RedisTemplateConfig`
**Пакет:** `com.auto_payments.redis`
**Аннотации:** `@Configuration`

**Метод:** `redisTemplate(RedisConnectionFactory connectionFactory)` → `RedisTemplate<String, Object>`
**Возвращает:** `RedisTemplate` с JSON сериализатором

> **Задание:** Создать `RedisTemplate` с кастомными сериализаторами.

---

### 8.5. RedisTTLManager

**Таз на `RedisTTLManager`:**

**Класс:** `RedisTTLManager`
**Пакет:** `com.auto_payments.redis`
**Аннотация:** `@Service`

**Метод:** `setTTL(String key, Duration ttl)` → `void`
**Принимает:** `String key`, `Duration ttl`

**Метод:** `getTTL(String key)` → `Long`
**Принимает:** `String key`
**Возвращает:** `Long` оставшееся время в секундах

> **Задание:** Создать менеджер TTL для Redis ключей.

---

### 8.6. RedisKeyBuilder

**Таз на `RedisKeyBuilder`:**

**Класс:** `RedisKeyBuilder`
**Пакет:** `com.auto_payments.redis`

**Метод:** `buildAutoPaymentKey(String id)` → `String`
**Принимает:** `String id`
**Возвращает:** `String` key pattern `"autoPayment:{id}"`

**Метод:** `buildOperationKey(String id)` → `String`
**Возвращает:** `String` key pattern `"operation:{id}"`

**Метод:** `buildRateLimitKey(String userId)` → `String`
**Возвращает:** `String` key pattern `"rateLimit:{userId}"`

> **Задание:** Создать builder для генерации Redis key patterns.

---

### 8.7. RedisStreamService

**Таз на `RedisStreamService`:**

**Класс:** `RedisStreamService`
**Пакет:** `com.auto_payments.streams`

**Метод:** `addEvent(String stream, Map<String, String> fields)` → `String`
**Принимает:** `String stream`, `Map<String, String> fields`
**Возвращает:** `String` ID добавленного сообщения
**Логика:** `XADD stream * field1 value1 field2 value2`

**Метод:** `readFromGroup(String stream, String group, String consumer, int count)` → `List<Map<String, String>>`
**Принимает:** `String stream`, `String group`, `String consumer`, `int count`
**Возвращает:** `List<Map<String, String>>`
**Логика:** `XREADGROUP GROUP group consumer COUNT count STREAMS stream >`

**Метод:** `acknowledge(String stream, String messageId)` → `void`
**Принимает:** `String stream`, `String messageId`
**Логика:** `XACK stream messageId`

> **Задание:** Создать сервис для Redis Streams (XADD, XREADGROUP, XACK).

---

### 8.8. ConsumerGroupManager

**Таз на `ConsumerGroupManager`:**

**Класс:** `ConsumerGroupManager`
**Пакет:** `com.auto_payments.streams`

**Метод:** `createGroup(String stream, String groupName)` → `void`
**Принимает:** `String stream`, `String groupName`
**Логика:** `XGROUP CREATE stream groupName $ MKSTREAM`

> **Задание:** Создать менеджер consumer groups для Redis Streams.

---

### 8.9. RedisMessagePublisher

**Таз на `RedisMessagePublisher`:**

**Класс:** `RedisMessagePublisher`
**Пакет:** `com.auto_payments.pubsub`

**Метод:** `publish(String channel, String message)` → `void`
**Принимает:** `String channel`, `String message`
**Логика:** `PUBLISH channel message`

> **Задание:** Создать publisher для Redis Pub/Sub.

---

### 8.10. RedisMessageListener

**Таз на `RedisMessageListener`:**

**Класс:** `RedisMessageListener`
**Пакет:** `com.auto_payments.pubsub`
**Реализует:** `MessageListener`

**Метод:** `onMessage(Message message, byte[] pattern)` → `void`
**Принимает:** `Message`, `byte[] pattern`
**Логика:** Извлечь channel и body → switch по channel → вызвать handler.

> **Задание:** Создать listener для Redis Pub/Sub.

---

### 8.11. RedisConfig

**Таз на `RedisConfig`:**

**Класс:** `RedisConfig`
**Пакет:** `com.auto_payments.config`
**Аннотации:** `@Configuration`

**Метод:** `redisConnectionFactory()` → `RedisConnectionFactory`
**Возвращает:** `LettuceConnectionFactory`

**Метод:** `redisTemplate()` → `RedisTemplate<String, String>`
**Возвращает:** `RedisTemplate` с `StringRedisSerializer`

> **Задание:** Создать конфигурацию Redis с Lettuce connection factory.

---

### 8.12. RedisKeyStats

**Таз на `RedisAdminController`:**

**Класс:** `RedisAdminController`
**Пакет:** `com.auto_payments.controller`
**Mapping:** `@RequestMapping("/api/v1/redis")`

**Метод:** `getKeyStats()` → `ResponseEntity<RedisKeyStats>`
**HTTP:** `GET /api/v1/redis/stats`
**Возвращает:** `ResponseEntity<RedisKeyStats>`
**Логика:** Получить информацию о ключах Redis через `DBSIZE`, `INFO keyspace`.

**DTO `RedisKeyStats`:**

| Поле | Тип | Описание |
|------|-----|----------|
| `totalKeys` | `Long` | Общее число ключей |
| `databases` | `Map<String, Long>` | Ключей по базам |

> **Задание:** Создать админ-контроллер для мониторинга Redis.

---

### Теория (roadmap)

- [ ] CAP theorem и BASE model

## 9. CAP Theorem

### 9.1. Три свойства

| Свойство           | Описание                                      |
|--------------------|-----------------------------------------------|
| `Consistency`      | Все узлы видят одни и те же данные            |
| `Availability`     | Каждый запрос получает ответ                  |
| `Partition tolerance` | Система работает при сетевых разделениях    |

### 9.2. Trade-offs

| Система    | CP | AP | Пример                                      |
|------------|----|----|---------------------------------------------|
| Redis Cluster | Да | Да | Sharding + replication                     |
| MongoDB    | Да | Да | Configurable consistency                    |
| Cassandra  | Нет | Да | Eventual consistency                        |
| PostgreSQL | Да | Нет | Strong consistency, no partition tolerance  |

### 9.3. Redis и CAP

| Configuration    | CP | AP | Обоснование                                   |
|------------------|----|----|-----------------------------------------------|
| Single node      | Да | Да | Нет partition, так что CP+AP                  |
| Cluster          | Да | Да | Настройка consistency через `cluster-require-full-coverage` |

---

### Теория (roadmap)

- [ ] MongoDB: document model, aggregation pipeline, indexing

## 10. MongoDB Basics

### 10.1. Document Model

**Collection: auto_payments**

```json
{
  "_id": ObjectId("..."),
  "name": "Оплата подписки",
  "amount": 299.99,
  "currency": "RUB",
  "period": "MONTH",
  "dayOfMonth": 15,
  "hourOfDay": 10,
  "status": "ACTIVE",
  "nextExecutionAt": ISODate("2026-01-15T10:00:00Z"),
  "operations": [
    {
      "_id": ObjectId("..."),
      "amount": 299.99,
      "status": "SUCCESS",
      "executedAt": ISODate("2026-12-14T10:00:00Z")
    }
  ],
  "createdAt": ISODate("2026-12-14T12:00:00Z"),
  "updatedAt": ISODate("2026-12-14T12:00:00Z")
}
```

### 10.2. Indexes

```javascript
// Single field
db.auto_payments.createIndex({ status: 1 })

// Compound
db.auto_payments.createIndex({ status: 1, period: 1 })

// TTL
db.auto_payments.createIndex({ nextExecutionAt: 1 }, { expireAfterSeconds: 0 })

// Text
db.auto_payments.createIndex({ name: "text", description: "text" })
```

### 10.3. Aggregation Pipeline

```javascript
db.auto_payments.aggregate([
    { $match: { status: "ACTIVE" } },
    { $group: { _id: "$period", total: { $sum: "$amount" }, count: { $sum: 1 } } },
    { $sort: { total: -1 } },
    { $limit: 10 }
])
```

---

### Теория (roadmap)

## 11. Ограничения

| Ограничение            | Значение                                    |
|------------------------|---------------------------------------------|
| Max key size           | 512 MB                                      |
| Max value size         | 512 MB                                      |
| Max databases          | 16 (0-15)                                   |
| Max clients            | 10000 (настраивается)                       |
| Max memory             | Настраивается (`maxmemory`)                 |

---

### Теория (roadmap)

## 12. HTTP-статусы (сводка)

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
