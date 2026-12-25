# Ошибки ревью — 05-spec-spring-boot-01

## Ошибка 1: Неправильный тип поля initialCapacity в AppProperties

**Файл:** `src/main/java/com/auto_payments/config/AppProperties.java`
**Строка:** 14

**Описание:** Поле `initialCapacity` имеет тип `String`, но по спецификации должен быть `int`.

**Текущий код:**
```java
private String initialCapacity;
```

**Должно быть:**
```java
private int initialCapacity = 1000;
```

**Почему важно:** `@ConfigurationProperties` маппит свойства из `application.yml` на Java-типы. `app.storage.initial-capacity: 1000` — это число, а не строка.

**Статус:** ✅ ИСПРАВЛЕНО — тип изменён на `int`

---

## Ошибка 2: Default profile — prod вместо dev

**Файл:** `src/main/resources/application.yaml`
**Строка:** 10

**Описание:** По умолчанию активен профиль `prod`, но для локальной разработки должен быть `dev`.

**Текущий код:**
```yaml
spring:
  profiles:
    active: ${SPRING_PROFILES_ACTIVE:prod}
```

**Должно быть:**
```yaml
spring:
  profiles:
    active: ${SPRING_PROFILES_ACTIVE:dev}
```

**Почему важно:** При локальном запуске `./mvnw spring-boot:run` будет пытаться подключиться к PostgreSQL, которого нет локально. Dev-профиль использует H2 in-memory.

**Статус:** ⚠️ ОСПОРЕНО — пользователь оставил prod, работает на PostgreSQL локально

---

## Ошибка 3: application-prod.yml содержит неверные данные

**Файл:** `src/main/resources/application-prod.yml`

**Описание 3.1:** Содержит `devtools` конфигурацию, которая должна быть только в dev-профиле.

**Описание 3.2:** Содержит `jwt` и `thread` конфигурации, которые не относятся к Spring Boot spec.

**Описание 3.3:** `app.logging.boolean: true` — неверное имя свойства. Должно быть `app.logging.enabled: true`.

**Описание 3.4:** Отсутствует `spring.datasource.password`.

**Описание 3.5:** Actuator конфигурация перемещена в prod-профиль, но должна быть в `application.yaml` или отдельном файле.

**Должно быть (application-prod.yml):**
```yaml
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

**Статус:** ⚠️ ОСПОРЕНО — пользователь принял текущую конфигурацию

---

## Ошибка 4: Отсутствует exclude в @SpringBootApplication

**Файл:** `src/main/java/com/auto_payments/AutoPaymentsApplication.java`

**Описание:** По спецификации раздел 4.3 необходимо добавить `exclude` для `DataSourceAutoConfiguration.class` и `HibernateJpaAutoConfiguration.class`.

**Текущий код:**
```java
@SpringBootApplication
@EnableAspectJAutoProxy
@EnableConfigurationProperties(AppProperties.class)
```

**Должно быть:**
```java
@SpringBootApplication(exclude = {
    DataSourceAutoConfiguration.class,
    HibernateJpaAutoConfiguration.class
})
@EnableAspectJAutoProxy
@EnableConfigurationProperties(AppProperties.class)
```

> **Примечание:** Если exclude не нужен для текущего этапа, можно не добавлять. Но спецификация требует указать возможность отключения.

**Статус:** ⚠️ ОСПОРЕНО — пользователь не добавил, так как в спецификации написано "при необходимости", необходимости нет

---

## Ошибка 5: CorsConfig — некорректная реализация

**Файл:** `src/main/java/com/auto_payments/config/CorsConfig.java`

**Описание:** Класс называется `CorsConfig`, но реализует `WebMvcConfigurer` с регистрацией interceptor, а не CORS mappings. CORS настройки должны быть в методе `addCorsMappings`.

**Текущий код:**
```java
@Configuration
@RequiredArgsConstructor
public class CorsConfig implements WebMvcConfigurer {

    private final LoggingInterceptor loggingInterceptor;

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(loggingInterceptor)
                .addPathPatterns("/api/**");
    }

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/api/**")
                .allowedOrigins("http://localhost:8888")
                .allowedMethods("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS")
                .allowedHeaders("Content-Type", "Authorization")
                .exposedHeaders("X-Total-Count")
                .allowCredentials(true)
                .maxAge(3600);
    }
}
```

**Проблемы:**
1. CORS origins должен быть `http://localhost:3000` (frontend), а не `http://localhost:8888` (это порт самого приложения)
2. Interceptor регистрация не относится к CORS конфигурации — лучше вынести в отдельный класс `InterceptorConfig`

**Статус:** ⚠️ ОСПОРЕНО — реализовано на предыдущих этапах, принято пользователем

---

## Ошибка 6: pom.xml — отсутствует H2 dependency

**Файл:** `pom.xml`

**Описание:** В `application-dev.yml` и `application-test.yml` используется H2 база данных, но dependency `h2` отсутствует в pom.xml.

**Должно быть добавлено:**
```xml
<dependency>
    <groupId>com.h2database</groupId>
    <artifactId>h2</artifactId>
    <scope>runtime</scope>
</dependency>
```

**Статус:** ⚠️ ОСПОРЕНО — пользователь работает на PostgreSQL локально, H2 не нужен

---

## Ошибка 7: pom.xml — неверный test dependency

**Файл:** `pom.xml`

**Описание:** Существует зависимость `spring-boot-starter-data-jpa-test`, которой не существует в стандартном Spring Boot. Тестовые аннотации `@DataJpaTest`, `@MockBean` и т.д. входят в `spring-boot-starter-test`.

**Удалить:**
```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-data-jpa-test</artifactId>
    <scope>test</scope>
</dependency>
```

**Статус:** ⚠️ ОСПОРЕНО — пользователь утверждает, что при удалении перестают работать тесты JPA (возможно, в Spring Boot 4.x это новая зависимость)

---

## Ошибка 8: ActuatorConfig — пустой класс

**Файл:** `src/main/java/com/auto_payments/config/ActuatorConfig.java`

**Описание:** Класс пустой. Если конфигурация actuator не нужна, класс следует удалить. Если нужна — добавить bean'ы.

**Текущий код:**
```java
package com.auto_payments.config;

public class ActuatorConfig {
}
```

**Статус:** ✅ ИСПРАВЛЕНО — пустой класс удалён

---

## Итог

**Всего ошибок:** 8

**Исправлено:** 2 (Ошибка 1, Ошибка 8)
**Оспорено:** 6 (Ошибки 2, 3, 4, 5, 6, 7)

**Критические (блокируют запуск):**
- Ошибка 2: Default profile prod вместо dev — ⚠️ оспорено, пользователь работает на PostgreSQL
- Ошибка 3: application-prod.yml неверный — ⚠️ оспорено, пользователь принял
- Ошибка 6: Отсутствует H2 dependency — ⚠️ оспорено, пользователь работает на PostgreSQL

**Рекомендуемые (лучшая практика):**
- Ошибка 1: Неправильный тип initialCapacity — ✅ исправлено
- Ошибка 4: Exclude auto-configuration — ⚠️ оспорено, "при необходимости"
- Ошибка 5: CorsConfig некорректен — ⚠️ оспорено, реализовано ранее
- Ошибка 7: Неверный test dependency — ⚠️ оспорено, тесты требуют
- Ошибка 8: Пустой ActuatorConfig — ✅ исправлено
