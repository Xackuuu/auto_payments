# Спецификация REST API — Testing (Unit + Integration)

## Структура файлов проекта

```
com.auto_payments
├── test/
│   ├── unit/
│   │   ├── AutoPaymentServiceTest.java    — @Mock, @InjectMocks
│   │   ├── AutoPaymentControllerTest.java — MockMvc
│   │   └── AutoPaymentRepositoryTest.java — @DataJpaTest
│   ├── integration/
│   │   ├── AutoPaymentIntegrationTest.java — @SpringBootTest
│   │   └── TestcontainersConfig.java       — PostgreSQL TestContainer
│   ├── wiremock/
│   │   └── WireMockConfig.java             — WireMock для внешних API
│   └── util/
│       ├── TestDataFactory.java            — Генерация тестовых данных
│       └── AssertionHelper.java            — Вспомогательные ассерты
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
├── dto/
│   ├── AutoPaymentCreateRequest.java
│   └── AutoPaymentResponse.java
└── AutoPaymentsApplication.java
```

## 1. Общие сведения

### Теория (roadmap)

- [ ] Arrange-Act-Assert pattern
- [ ] Test doubles: stub, mock, fake, spy

| Параметр         | Значение                                                        |
|------------------|-----------------------------------------------------------------|
| Тема             | Testing — Unit Testing + Integration Testing                    |
| Подтемы roadmap  | JUnit 5, Mockito, Arrange-Act-Assert, Test doubles, @SpringBootTest, @DataJpaTest, @WebMvcTest, Test containers, Embedded servers |
| Уровень          | Senior Java — покрытие тестами 80%+                             |

---

## 2. Unit Testing

### 2.1. JUnit 5

**Зависимости:**

```xml
<dependency>
    <groupId>org.junit.jupiter</groupId>
    <artifactId>junit-jupiter</artifactId>
    <scope>test</scope>
</dependency>
<dependency>
    <groupId>org.mockito</groupId>
    <artifactId>mockito-junit-jupiter</artifactId>
    <scope>test</scope>
</dependency>
```

### 2.2. Аннотации JUnit 5

| Аннотация                  | Описание                                      |
|----------------------------|-----------------------------------------------|
| `@Test`                    | Тестовый метод                                |
| `@BeforeEach`              | Перед каждым тестом                            |
| `@AfterEach`               | После каждого теста                           |
| `@BeforeAll`               | Перед всеми тестами (static)                  |
| `@AfterAll`                | После всех тестов (static)                    |
| `@Nested`                  | Вложенные тестовые классы                     |
| `@DisplayName`             | Отображаемое имя теста                        |
| `@Disabled`                | Отключить тест                                |
| `@ParameterizedTest`       | Параметризованный тест                        |
| `@RepeatedTest`            | Многократный тест                             |
| `@TestFactory`             | Фабрика динамических тестов                   |

### 2.3. Assertions

```java
// Basic
assertThat(result).isNotNull();
assertThat(result).isEqualTo(expected);
assertThat(result).isGreaterThan(0);
assertThat(result).isInstanceOf(AutoPayment.class);
assertThat(list).hasSize(5);
assertThat(list).contains(item1, item2);
assertThat(map).hasEntryContaining(key, value);

// Exceptions
assertThrows(OptimisticLockException.class, () -> service.update(payment));

// Null checks
assertThat(result).isNotNull();
assertThat(result).isNull();

// Custom messages
assertThat(result).isEqualTo(expected, "Payment amount should match");
```

### 2.4. Arrange-Act-Assert Pattern

**ТЗ на тест контроллера:**

**Класс:** `AutoPaymentControllerTest`
**Метод:** `shouldCreateAutoPaymentWithValidData()` → `void`
**Аннотации:** `@Test`, `@DisplayName("Should create auto payment with valid data")`

**Arrange (Подготовка):**
1. Создать `AutoPaymentCreateRequest` с валидными данными (name, amount=299.99, currency=RUB, period=MONTH)
2. Создать ожидаемый `AutoPayment` с ID и заполненными полями
3. Мокировать `service.create(any())` → `willReturn(expectedPayment)`

**Act (Действие):**
4. Вызвать `controller.create(request)`

**Assert (Проверка):**
5. Проверить `response.getStatusCode() == HttpStatus.CREATED`
6. Проверить `response.getBody().getName() == "Оплата подписки"`
7. Проверить `response.getBody().getAmount() == 299.99`

> **Задание:** Написать тест по паттерну Arrange-Act-Assert для метода создания автоплатежа.

---

### Теория (roadmap)

- [ ] JUnit 5: @Test, @BeforeEach, @Nested, parameterized tests
- [ ] Arrange-Act-Assert pattern
- [ ] Test doubles: stub, mock, fake, spy
- [ ] Mockito: @Mock, @InjectMocks, when/thenReturn, verify
- [ ] Test coverage metrics (line, branch, mutation)

## 3. Mockito

### 3.1. Test doubles

| Type       | Описание                                      | Mockito аннотация   |
|------------|-----------------------------------------------|---------------------|
| `Stub`     | Возвращает заранее определённые значения       | `@Spy`              |
| `Mock`     | Полностью подменяет объект                    | `@Mock`             |
| `Fake`     | Упрощённая реализация (in-memory DB)          | Ручное создание     |
| `Spy`      | Частичный mock (вызывает реальные методы)     | `@Spy`              |

### 3.2. Mockito аннотации

| Аннотация          | Описание                                      |
|--------------------|-----------------------------------------------|
| `@Mock`            | Создаёт mock объекта                          |
| `@InjectMocks`     | Внедряет mocks в объект                       |
| `@Spy`             | Создаёт spy (частичный mock)                  |
| `@Captor`          | ArgumentCaptor для захвата параметров         |

### 3.3. When/ThenReturn — Паттерны мокирования

**Основные паттерны:**

| Паттерн | Описание |
|---------|----------|
| `given(service.findById("id")).willReturn(payment)` | Возврат значения |
| `given(service.findById("id")).willThrow(Exception.class)` | Бросок исключения |
| `given(service.findAll()).willReturn(Page.empty()).willReturn(Page.of(items))` | Последовательные возвраты |
| `given(service.count()).willAnswer(invocation -> repository.count())` | Динамический ответ |
| `doThrow(Exception.class).when(service).delete("id")` | Mock бросает исключение |
| `doNothing().when(service).pause(any())` | Mock ничего не делает |

> **Задание:** Использовать эти паттерны в unit-тестах сервиса.

---

### 3.4. Verify — Проверка вызовов

**Основные паттерны:**

| Паттерн | Описание |
|---------|----------|
| `verify(service, times(1)).create(any())` | Проверить что метод вызван 1 раз |
| `verify(service, never()).delete(any())` | Проверить что метод НЕ вызван |
| `verify(service, timeout(1000)).execute(any())` | Проверка с таймаутом 1 сек |
| `ArgumentCaptor.forClass(AutoPayment.class)` + `verify(repo).save(captor.capture())` | Захват аргумента для проверки |

> **Задание:** Использовать `verify` для проверки вызовов репозитория и `ArgumentCaptor` для проверки переданных данных.

---

### 3.5. Argument Matchers

**Основные matchers:**

| Matcher | Описание |
|---------|----------|
| `anyString()` | Любой String |
| `any()` | Любой объект |
| `eq(value)` | Конкретное значение |
| `greaterThan(value)` | Больше значения |
| `any(AutoPaymentCreateRequest.class)` | Любой Request конкретного типа |

> **Задание:** Использовать matchers в `given()` и `verify()`.

---

### 3.6. Assertion Helpers

**ТЗ на `AssertionHelper`:**

**Класс:** `AssertionHelper`
**Пакет:** `com.auto_payments.test.util`
**Метод:** `assertAutoPaymentResponse(AutoPaymentResponse response, String expectedName, BigDecimal expectedAmount)` → `void`
**Принимает:** `AutoPaymentResponse`, `String`, `BigDecimal`
**Логика:** Проверяет name и amount ответа через `assertThat()`.

**Метод:** `assertErrorResponse(ResponseEntity<?> response, int expectedStatus, String expectedTitle)` → `void`
**Принимает:** `ResponseEntity<?>`, `int`, `String`
**Логика:** Проверяет статус и title ошибки.

> **Задание:** Создать вспомогательные ассерты для уменьшения дублирования в тестах.

---

### Теория (roadmap)

- [ ] Mockito: @Mock, @InjectMocks, when/thenReturn, verify
- [ ] Test doubles: stub, mock, fake, spy

## 4. Тесты контроллеров (@WebMvcTest)

### 4.1. Тест создания автоплатежа

**ТЗ на тест контроллера:**

**Класс:** `AutoPaymentControllerCreateTest`
**Пакет:** `com.auto_payments.test.unit.controller`
**Аннотации:** `@WebMvcTest(AutoPaymentController.class)`
**Зависимости:** `MockMvc`, `@MockBean AutoPaymentService`
**Метод:** `shouldCreateAutoPayment()` → `void`
**Логика:**
1. Мокировать `service.create(any())` → вернуть `AutoPaymentResponse`
2. Отправить POST `/api/v1/auto-payments` с JSON телом
3. Проверить: `status().isCreated()`, `jsonPath("$.id").isNotEmpty()`, `jsonPath("$.name").value(...)`
4. Проверить заголовок `Location`

---

### 4.2. Тест валидации

**Таз на тест валидации:**

**Метод:** `shouldReturn422ForInvalidPayment()` → `void`
**Логика:**
1. Отправить POST с невалидным телом (name="", amount=0, currency="INVALID")
2. Проверить: `status().isUnprocessableEntity()`, `jsonPath("$.status").value(422)`, `jsonPath("$.errors").isArray()`

---

### 4.3. Тест пагинированного списка

**Таз на тест пагинации:**

**Метод:** `shouldReturnPaginatedAutoPayments()` → `void`
**Логика:**
1. Мокировать `service.findAll(any())` → вернуть `Page<AutoPaymentResponse>`
2. Отправить GET `/api/v1/auto-payments?page=0&size=20&sort=createdAt:DESC`
3. Проверить: `status().isOk()`, `jsonPath("$.content").isArray()`, `jsonPath("$.page.number").value(0)`

---

### 4.4. Тест получения по ID

**Таз на тест получения по ID:**

**Метод:** `shouldReturnAutoPaymentById()` → `void`
**Логика:**
1. Мокировать `service.findById("id")` → вернуть `AutoPaymentResponse`
2. Отправить GET `/api/v1/auto-payments/{id}`
3. Проверить: `status().isOk()`, тело ответа совпадает с моком

**Метод:** `shouldReturn404ForNonExistentPayment()` → `void`
**Логика:**
1. Мокировать `service.findById("nonexistent")` → `willThrow(ResourceNotFoundException.class)`
2. Отправить GET → проверить `status().isNotFound()`

---

### 4.5. Тест удаления

**Таз на тест удаления:**

**Метод:** `shouldDeleteAutoPayment()` → `void`
**Логика:**
1. Мокировать `service.delete("id")` → `willReturn(void)`
2. Отправить DELETE `/api/v1/auto-payments/{id}`
3. Проверить: `status().isNoContent()`

**Метод:** `shouldReturn409ForDeletingActivePayment()` → `void`
**Логика:**
1. Мокировать `service.delete("id")` → `willThrow(ConflictException.class)`
2. Отправить DELETE → проверить `status().isConflict()`

> **Задание:** Создать все тесты контроллера по ТЗ выше.

---

### Теория (roadmap)

- [ ] @SpringBootTest, @DataJpaTest, @WebMvcTest

## 5. Тесты сервисов (@SpringBootTest + Mockito)

### 5.1. Unit тест сервиса

**Таз на unit-тест сервиса:**

**Класс:** `AutoPaymentServiceTest`
**Пакет:** `com.auto_payments.test.unit.service`
**Аннотации:** `@ExtendWith(MockitoExtension.class)`
**Mock поля:** `AutoPaymentRepository`, `ApplicationEventPublisher`
**Inject поля:** `AutoPaymentService`

**Метод 1:** `shouldCreateAutoPaymentAndPublishEvent()` → `void`
**Логика:**
1. Мокировать `repository.save(any())` → вернуть сохранённый `AutoPayment`
2. Вызвать `service.create(request)`
3. Проверить: `response.getId()` не null, `repository.save()` вызван 1 раз, `eventPublisher.publishEvent()` вызван 1 раз

**Метод 2:** `shouldThrowExceptionForNonExistentPayment()` → `void`
**Логика:**
1. Мокировать `repository.findById("nonexistent")` → `Optional.empty()`
2. Вызвать `service.findById("nonexistent")`
3. Проверить: бросается `ResourceNotFoundException` с сообщением "AutoPayment not found"

> **Задание:** Создать unit-тест сервиса с `@MockitoExtension`, проверить создание и ошибку NotFound.

---

### Теория (roadmap)

- [ ] Mockito: @Mock, @InjectMocks, when/thenReturn, verify
- [ ] Arrange-Act-Assert pattern

## 6. Тесты репозиториев (@DataJpaTest)

### 6.1. Basic repository tests

**Таз на тесты репозитория:**

**Класс:** `AutoPaymentRepositoryTest`
**Пакет:** `com.auto_payments.test.unit.repository`
**Аннотации:** `@DataJpaTest`
**Зависимости:** `AutoPaymentRepository`

**Метод 1:** `shouldSaveAndFindAutoPayment()` → `void`
**Логика:** Создать `AutoPayment` → сохранить → найти по ID → проверить name

**Метод 2:** `shouldFindByStatus()` → `void`
**Логика:** Сохранить 2 платежа (ACTIVE, PAUSED) → найти по ACTIVE → проверить `hasSize(1)`

**Метод 3:** `shouldFindByStatusAndPeriod()` → `void`
**Логика:** Сохранить 3 платежа → найти по статусу+периоду → проверить `hasSize(1)`

---

### 6.2. Specification tests

**Таз на тест спецификаций:**

**Метод:** `shouldFindWithCombinedSpecifications()` → `void`
**Логика:**
1. Сохранить 3 платежа (ACTIVE/MONTH/299.99, ACTIVE/WEEK/499.99, PAUSED/MONTH/299.99)
2. Создать `Specification.where(hasStatus(ACTIVE)).and(hasAmountBetween(100, 500))`
3. Вызвать `repository.findAll(spec, PageRequest.of(0, 10))`
4. Проверить `getTotalElements() == 1`

> **Задание:** Создать все тесты репозитория по ТЗ выше.

---

### Теория (roadmap)

- [ ] @SpringBootTest, @DataJpaTest, @WebMvcTest
- [ ] Test database setup и teardown

## 7. Integration Testing (@SpringBootTest)

### 7.1. Integration test — полный CRUD flow

**Таз на интеграционный тест:**

**Класс:** `AutoPaymentIntegrationTest`
**Пакет:** `com.auto_payments.test.integration`
**Аннотации:** `@SpringBootTest(webEnvironment = RANDOM_PORT)`, `@AutoConfigureTestDatabase`
**Зависимости:** `TestRestTemplate`, `AutoPaymentRepository`

**Метод:** `fullFlowTest()` → `void`
**Логика:**
1. **Create:** POST `/api/v1/auto-payments` → проверить что `created != null` и `created.id != null`
2. **Find:** GET `/api/v1/auto-payments/{id}` → проверить что `found.name == created.name`
3. **Update:** PUT `/api/v1/auto-payments/{id}` с обновлённым телом → проверить 200 OK
4. **Delete:** DELETE `/api/v1/auto-payments/{id}` → проверить 204 No Content
5. **Verify:** GET `/api/v1/auto-payments/{id}` → проверить 404 Not Found

> **Задание:** Создать интеграционный тест с полным CRUD flow через `TestRestTemplate`.

---

### 7.2. Тесты изменения статуса

**Таз на тест статуса:**

**Метод:** `shouldTransitionFromActiveToPaused()` → `void`
**Логика:**
1. Создать автоплатёж (POST)
2. Изменить статус на PAUSED (PATCH `/api/v1/auto-payments/{id}/status`)
3. Проверить 200 OK с новым статусом

**Метод:** `shouldRejectInvalidStatusTransition()` → `void`
**Логика:**
1. Создать автоплатёж
2. Попытаться перейти ACTIVE → COMPLETED (недопустимо)
3. Проверить 422 Unprocessable Entity

---

### 7.3. Тесты операций

**Таз на тесты операций:**

**Метод:** `shouldGetOperationsForAutoPayment()` → `void`
**Логика:**
1. Создать автоплатёж
2. Создать операцию (POST `/api/v1/auto-payments/{id}/operations`)
3. Получить операции (GET `/api/v1/auto-payments/{id}/operations`)
4. Проверить что операции возвращены с правильной пагинацией

> **Задание:** Создать все интеграционные тесты по ТЗ выше.

---

### Теория (roadmap)

- [ ] @SpringBootTest, @DataJpaTest, @WebMvcTest
- [ ] Integration testing с TestRestTemplate / WebTestClient

## 8. Test Containers

### 8.1. PostgreSQL Test Container

**ТЗ на конфигурацию TestContainers:**

**Класс:** `TestcontainersConfig`
**Пакет:** `com.auto_payments.test.integration`
**Аннотации:** `@TestConfiguration`, `@DynamicPropertySource`
**Static поле:** `PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16")`
**Настройка контейнера:**
- `withDatabaseName("autopayments_test")`
- `withUsername("test")`
- `withPassword("test")`

**Метод:** `properties(DynamicPropertyRegistry registry)` → `void`
**Аннотация:** `@DynamicPropertySource`
**Логика:** Регистрирует свойства:
- `spring.datasource.url` → `postgres::getJdbcUrl`
- `spring.datasource.username` → `postgres::getUsername`
- `spring.datasource.password` → `postgres::getPassword`

---

### 8.2. Redis Test Container

**Таз на конфигурацию Redis TestContainer:**

**Static поле:** `RedisContainer redis = new RedisContainer("redis:7-alpine")`

**Метод:** `redisProperties(DynamicPropertyRegistry registry)` → `void`
**Аннотация:** `@DynamicPropertySource`
**Логика:** Регистрирует свойства:
- `spring.data.redis.host` → `redis::getHost`
- `spring.data.redis.port` → `redis::getFirstMappedPort`

> **Задание:** Создать `@TestConfiguration` классы с TestContainers для PostgreSQL и Redis.

---

### 8.3. WireMock для внешних API

**Таз на `WireMockConfig`:**

**Класс:** `WireMockConfig`
**Пакет:** `com.auto_payments.test.wiremock`
**Аннотации:** `@TestConfiguration`
**Метод:** `wireMockServer()` → `WireMockServer`
**Возвращает:** настроенный `WireMockServer` на случайном порту

**Метод:** `wireMockProperties(DynamicPropertyRegistry registry, WireMockServer server)` → `void`
**Аннотация:** `@DynamicPropertySource`
**Логика:** Регистрирует `http.server.base-url` → `server::baseUrl`

> **Задание:** Создать конфигурацию WireMock для мокирования внешних HTTP API.

---

### 8.4. TestDataFactory

**Таз на `TestDataFactory`:**

**Класс:** `TestDataFactory`
**Пакет:** `com.auto_payments.test.util`

**Метод:** `createValidAutoPayment()` → `AutoPayment`
**Возвращает:** валидный `AutoPayment` с UUID, name, amount, currency, period, status, timestamps

**Метод:** `createValidAutoPaymentCreateRequest()` → `AutoPaymentCreateRequest`
**Возвращает:** валидный DTO для создания

**Метод:** `createValidOperation()` → `Operation`
**Возвращает:** валидную `Operation` с autoPaymentId, amount, currency, status, executedAt

**Метод:** `createRandomUUID()` → `String`
**Возвращает:** случайный UUID v4

> **Задание:** Создать утилиту для генерации тестовых данных.

---

### Теория (roadmap)

- [ ] Test containers (PostgreSQL, Redis, Kafka)
- [ ] Testcontainers best practices — управление жизненным циклом

## 9. Coverage Metrics

### 9.1. Целевые метрики

| Метрика          | Целевое значение | Описание                              |
|------------------|------------------|---------------------------------------|
| Line coverage    | 80%+             | Покрытие строк кода                   |
| Branch coverage  | 75%+             | Покрытие ветвлений                    |
| Mutation score   | 70%+             | PIT mutation testing                  |

### 9.2. PIT Mutation Testing

```xml
<plugin>
    <groupId>org.pitest</groupId>
    <artifactId>pitest-maven</artifactId>
    <version>1.15.0</version>
    <configuration>
        <targetClasses>
            <param>com.auto_payments.*</param>
        </targetClasses>
        <targetTests>
            <param>com.auto_payments.*Test</param>
        </targetTests>
        <mutationThreshold>70</mutationThreshold>
    </configuration>
</plugin>
```

---

### Теория (roadmap)

- [ ] Test coverage metrics (line, branch, mutation)
- [ ] Mutation testing (PIT) — как работает, зачем нужно, почему простое покрытие недостаточно
- [ ] PIT (Pitest) — настройка mutation testing, какие мутации проверять

## 10. Test Profiles

### 10.1. Переключение между БД

| Profile  | База данных    | Конфигурация                              |
|----------|----------------|-------------------------------------------|
| `test-h2`| H2 in-memory   | Быстро, без внешних зависимостей          |
| `test-tc`| Testcontainers | Реальная PostgreSQL, интеграционные тесты |
| `test-real`| Real DB      | Локальная PostgreSQL                      |

### 10.2. @ActiveProfiles

```java
@SpringBootTest
@ActiveProfiles("test-h2")
class AutoPaymentServiceH2Test { ... }

@SpringBootTest
@ActiveProfiles("test-tc")
class AutoPaymentServiceTestContainerTest { ... }
```

---

### Теория (roadmap)

- [ ] Test profiles — переключение между H2, Testcontainers, real DB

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
