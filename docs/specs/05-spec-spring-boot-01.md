# Спецификация REST API — Spring Boot

## Структура файлов проекта

```
com.auto_payments
├── config/
│   ├── AppProperties.java           — @ConfigurationProperties(prefix = "app")
│   ├── CorsConfig.java              — CORS Configuration
│   └── ActuatorConfig.java          — Custom health indicators
├── health/
│   └── AutoPaymentHealthIndicator.java — HealthIndicator
├── model/
│   ├── AutoPayment.java
│   └── Operation.java
├── repository/
│   ├── AutoPaymentRepository.java
│   └── OperationRepository.java
├── service/
│   ├── AutoPaymentService.java
│   └── OperationService.java
├── controller/
│   ├── AutoPaymentController.java
│   └── OperationController.java
├── exception/
│   ├── AutoPaymentExceptionHandler.java
│   └── ErrorResponse.java
├── dto/
│   ├── AutoPaymentCreateRequest.java
│   ├── AutoPaymentResponse.java
│   └── ErrorResponse.java
├── properties/
│   ├── application.yml              — основные настройки
│   ├── application-dev.yml          — dev профиль
│   ├── application-test.yml         — test профиль
│   └── application-prod.yml         — prod профиль
└── AutoPaymentsApplication.java
```

## 1. Общие сведения

### Теория (roadmap)

- [ ] Spring Boot starters
- [ ] Auto-configuration и @EnableAutoConfiguration

| Параметр         | Значение                                                        |
|------------------|-----------------------------------------------------------------|
| Тема             | Spring Boot                                                     |
| Подтемы roadmap  | Profiles, Starters, application.yml, Externalized config, Auto-configuration, DevTools, Embedded servers, Actuator, Spring Boot Test |
| Уровень          | Senior Java — глубокое понимание auto-configuration и boot      |

---

## 2. Profiles

### 2.1. Профили приложения

| Profile  | Назначение                                      | Активация                              |
|----------|-------------------------------------------------|----------------------------------------|
| `dev`    | Локальная разработка (H2, debug logging)        | `spring.profiles.active=dev`           |
| `test`   | Тестирование (H2, Testcontainers)               | `spring.profiles.active=test`          |
| `prod`   | Продакшен (PostgreSQL, info logging)            | `spring.profiles.active=prod`          |
| `ci`     | CI/CD pipeline (H2, без автоплатежей)           | `spring.profiles.active=ci`            |

### 2.2. Конфигурация по профилям

```yaml
spring:
  profiles:
    active: ${SPRING_PROFILES_ACTIVE:dev}

---
# profile: dev
spring:
  config:
    activate:
      on-profile: dev
  datasource:
    url: jdbc:h2:mem:autopayments;DB_CLOSE_DELAY=-1
    driver-class-name: org.h2.Driver
    username: sa
    password:
  jpa:
    database-platform: org.hibernate.dialect.H2Dialect
    hibernate:
      ddl-auto: create-drop
    show-sql: true
  h2:
    console:
      enabled: true
      path: /h2-console
  devtools:
    restart:
      enabled: true
logging:
  level:
    com.auto_payments: DEBUG
    org.hibernate.SQL: DEBUG

---
# profile: test
spring:
  config:
    activate:
      on-profile: test
  datasource:
    url: jdbc:h2:mem:testdb;DB_CLOSE_DELAY=-1
    driver-class-name: org.h2.Driver
  jpa:
    database-platform: org.hibernate.dialect.H2Dialect
    hibernate:
      ddl-auto: create-drop

---
# profile: prod
spring:
  config:
    activate:
      on-profile: prod
  datasource:
    url: ${DB_URL:jdbc:postgresql://localhost:5432/autopayments}
    driver-class-name: org.postgresql.Driver
    username: ${DB_USERNAME:postgres}
    password: ${DB_PASSWORD:postgres}
  jpa:
    database-platform: org.hibernate.dialect.PostgreSQLDialect
    hibernate:
      ddl-auto: validate
    properties:
      hibernate:
        dialect: org.hibernate.dialect.PostgreSQLDialect
        jdbc:
          time_zone: UTC
  flyway:
    enabled: true
    locations: classpath:db/migration
logging:
  level:
    com.auto_payments: INFO
    org.hibernate.SQL: WARN
```

---

### Теория (roadmap)

- [ ] Profiles (dev, prod, test и т.д.)
- [ ] Externalized Configuration

## 3. Externalized Configuration

### 3.1. Источники конфигурации (по убыванию приоритета)

| Источник                                   | Пример                                              |
|--------------------------------------------|-----------------------------------------------------|
| Командная строка                           | `--spring.profiles.active=prod`                     |
| System properties                          | `System.setProperty()`                              |
| OS environment variables                   | `DB_URL=...`                                        |
| application-{profile}.yml                 | `spring.datasource.url: jdbc:postgresql://...`      |
| application.yml                            | `spring.application.name: auto_payments`            |
| @PropertySource                            | `@PropertySource("classpath:custom.properties")`    |
| @ConfigurationProperties                   | `@ConfigurationProperties(prefix = "app")`          |

### 3.2. @ConfigurationProperties

```java
@ConfigurationProperties(prefix = "app")
@Data
public class AppProperties {
    private Storage storage = new Storage();
    private Logging logging = new Logging();

    @Data
    public static class Storage {
        private int initialCapacity = 1000;
        private float loadFactor = 0.75f;
    }

    @Data
    public static class Logging {
        private boolean enabled = true;
        private String level = "INFO";
    }
}
```

**application.yml:**

```yaml
app:
  storage:
    initial-capacity: 2000
    load-factor: 0.8
  logging:
    enabled: true
    level: DEBUG
```

---

### Теория (roadmap)

- [ ] application.properties / application.yml
- [ ] Externalized Configuration

## 4. Auto-configuration

### 4.1. @EnableAutoConfiguration

**Механизм:** Spring Boot сканирует `META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports` и автоматически конфигурирует бина на основе classpath и существующих bean.

### 4.2. Условные аннотации

| Аннотация                    | Поведение                                     |
|------------------------------|-----------------------------------------------|
| `@ConditionalOnClass`        | Применить, если класс есть в classpath        |
| `@ConditionalOnMissingBean`  | Применить, если бин ещё не определён          |
| `@ConditionalOnProperty`     | Применить, если свойство существует           |
| `@ConditionalOnWebApplication` | Применить, если веб-приложение              |
| `@ConditionalOnNotWebApplication` | Применить, если НЕ веб-приложение        |

### 4.3. Отключение auto-configuration

```java
@SpringBootApplication(exclude = {
    DataSourceAutoConfiguration.class,
    HibernateJpaAutoConfiguration.class
})
```

---

### Теория (roadmap)

- [ ] Auto-configuration и @EnableAutoConfiguration
- [ ] @ConditionalOnClass, @ConditionalOnMissingBean и др.

## 5. Starters

### 5.1. Используемые starters

| Starter                              | Зависимости                                       |
|--------------------------------------|---------------------------------------------------|
| `spring-boot-starter-webmvc`         | Spring MVC, Tomcat, Jackson, Validation          |
| `spring-boot-starter-data-jpa`       | Hibernate, Spring Data JPA                        |
| `spring-boot-starter-validation`     | Hibernate Validator                               |
| `spring-boot-starter-actuator`       | Health, metrics, info endpoints                   |
| `spring-boot-starter-test`           | JUnit 5, Mockito, MockMvc, Testcontainers         |
| `postgresql`                         | PostgreSQL JDBC driver                            |
| `h2`                                 | H2 in-memory database (test/dev)                  |
| `resilience4j-spring-boot3`          | Circuit breaker, rate limiter, retry, bulkhead   |

### 5.2. Транзитивные зависимости

```
spring-boot-starter-webmvc
├── spring-boot-starter
│   ├── spring-boot
│   ├── spring-boot-autoconfigure
│   └── spring-boot-starter-logging (Logback)
├── spring-webmvc
├── jackson-databind
└── spring-boot-starter-validation
    └── hibernate-validator
```

---

### Теория (roadmap)

- [ ] Spring Boot starters
- [ ] Транзитивные зависимости starters

## 6. Embedded Servers

### 6.1. Tomcat (по умолчанию)

| Параметр                     | Значение по умолчанию | Описание                              |
|------------------------------|-----------------------|---------------------------------------|
| `server.port`                | 8080                  | Порт HTTP                             |
| `server.servlet.context-path`| `/`                   | Context path                          |
| `server.tomcat.threads.max`  | 200                   | Максимум потоков                      |
| `server.tomcat.threads.min-spare` | 10              | Минимум空闲 потоков                   |
| `server.tomcat.max-connections` | 8192              | Максимум подключений                  |
| `server.connection-timeout`  | 10000 мс              | Таймаут подключения                   |
| `server.error.include-message`| always               | Сообщение об ошибке в ответе          |

### 6.2. Альтернативные серверы

| Server     | Starter                              | Когда использовать                    |
|------------|--------------------------------------|---------------------------------------|
| Tomcat     | (по умолчанию)                       | Default, production-ready             |
| Jetty      | `spring-boot-starter-jetty`          | HTTP/2, concurrent requests           |
| Undertow   | `spring-boot-starter-undertow`       | Высокая производительность            |

---

### Теория (roadmap)

- [ ] Embedded servers (Tomcat, Jetty, Undertow)

## 7. Actuator

### 7.1. Endpoints

| Endpoint       | URL                    | Описание                              |
|----------------|------------------------|---------------------------------------|
| `health`       | `/actuator/health`     | Состояние приложения                  |
| `info`         | `/actuator/info`       | Информация о приложении               |
| `metrics`      | `/actuator/metrics`    | Метрики (JVM, HTTP, DB)               |
| `env`          | `/actuator/env`        | Environment properties                |
| `beans`        | `/actuator/beans`      | Все бины в контексте                  |
| `mappings`     | `/actuator/mappings`   | Все URL mappings                    |
| `loggers`      | `/actuator/loggers`    | Управление логированием               |
| `threaddump`   | `/actuator/threaddump` | Thread dump                           |

### 7.2. Health Indicators

| Indicator        | Состояние `UP`                          | Состояние `DOWN`                    |
|------------------|-----------------------------------------|-------------------------------------|
| `db`             | PostgreSQL connection successful         | Connection failed                   |
| `diskSpace`      | Free space > 10%                        | Free space < 10%                    |
| `liveness`       | Always UP                               | —                                   |
| `readiness`      | Application ready to receive requests   | Application not ready               |

### 7.3. Health Response

```json
{
  "status": "UP",
  "components": {
    "db": {
      "status": "UP",
      "details": {
        "database": "PostgreSQL",
        "validation": true
      }
    },
    "diskSpace": {
      "status": "UP",
      "details": {
        "total": 500000000,
        "free": 200000000,
        "threshold": 10485760
      }
    },
    "liveness": {
      "status": "UP"
    },
    "readiness": {
      "status": "UP"
    }
  }
}
```

### 7.4. Custom Actuator

```java
@Component
public class AutoPaymentHealthIndicator implements HealthIndicator {
    @Override
    public Health health() {
        int activePayments = autoPaymentService.countActive();
        if (activePayments > 10000) {
            return Health.down()
                .withDetail("activePayments", activePayments)
                .withDetail("message", "Too many active payments")
                .build();
        }
        return Health.up()
            .withDetail("activePayments", activePayments)
            .build();
    }
}
```

---

### Теория (roadmap)

- [ ] Actuator: health, metrics, info endpoints
- [ ] Custom actuators

## 8. DevTools

### 8.1. Настройка

```yaml
spring:
  devtools:
    restart:
      enabled: true
      additional-paths: src/main/java
      exclude: static/**,templates/**
    livereload:
      enabled: true
      port: 35729
```

### 8.2. Возможности

| Возможность                | Описание                                      |
|----------------------------|-----------------------------------------------|
| Automatic restart          | Перезапуск при изменении classpath            |
| LiveReload                 | Автообновление браузера                          |
| Remote application         | Remote debugging                              |
| Property overrides         | Dev-specific defaults                         |

---

### Теория (roadmap)

- [ ] DevTools

## 9. Spring Boot Test

### 9.1. Аннотации тестирования

| Аннотация              | Описание                                      |
|------------------------|-----------------------------------------------|
| `@SpringBootTest`      | Полный контекст Spring, все бины              |
| `@WebMvcTest`          | Только MVC-компоненты (контроллеры)           |
| `@DataJpaTest`         | Только JPA-компоненты (репозитории)           |
| `@MockBean`            | Mock бина в контексте                         |
| `@TestConfiguration`   | Тестовая конфигурация                         |
| `@AutoConfigureTestDatabase` | Переопределение тестовой БД             |

### 9.2. @SpringBootTest

```java
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class AutoPaymentIntegrationTest {
    @Autowired
    private TestRestTemplate restTemplate;

    @Autowired
    private AutoPaymentRepository repository;

    @Test
    void shouldCreateAutoPayment() {
        // test
    }
}
```

### 9.3. @WebMvcTest

```java
@WebMvcTest(AutoPaymentController.class)
class AutoPaymentControllerTest {
    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private AutoPaymentService service;

    @Test
    void shouldCreateAutoPayment() throws Exception {
        given(service.create(any())).willReturn(autoPayment);
        mockMvc.perform(post("/api/v1/auto-payments")
                .contentType(APPLICATION_JSON)
                .content(json))
            .andExpect(status().isCreated());
    }
}
```

### 9.4. @DataJpaTest

```java
@DataJpaTest
class AutoPaymentRepositoryTest {
    @Autowired
    private AutoPaymentRepository repository;

    @Test
    void shouldFindByStatus() {
        repository.save(autoPayment);
        List<AutoPayment> result = repository.findByStatus(ACTIVE);
        assertThat(result).hasSize(1);
    }
}
```

---

### Теория (roadmap)

- [ ] Spring Boot Test — @SpringBootTest, @WebMvcTest, @DataJpaTest

## 10. Ограничения

| Ограничение            | Значение                                    |
|------------------------|---------------------------------------------|
| Порт сервера           | 8080 (по умолчанию)                         |
| Контекст path          | `/` (по умолчанию)                          |
| Максимум потоков       | 200 (Tomcat)                                |
| Таймаут подключения    | 10000 мс                                    |
| Profiles               | dev, test, prod, ci                         |

---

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
