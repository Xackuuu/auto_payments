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

```java
@Test
@DisplayName("Should create auto payment with valid data")
void shouldCreateAutoPaymentWithValidData() {
    // Arrange
    AutoPaymentCreateRequest request = new AutoPaymentCreateRequest();
    request.setName("Оплата подписки");
    request.setAmount(new BigDecimal("299.99"));
    request.setCurrency("RUB");
    request.setPeriod("MONTH");
    request.setDayOfMonth(15);
    request.setHourOfDay(10);

    AutoPayment expectedPayment = new AutoPayment();
    expectedPayment.setId("550e8400-e29b-41d4-a716-446655440000");
    expectedPayment.setName("Оплата подписки");
    expectedPayment.setAmount(new BigDecimal("299.99"));

    given(service.create(any(AutoPaymentCreateRequest.class))).willReturn(expectedPayment);

    // Act
    ResponseEntity<AutoPaymentResponse> response = controller.create(request);

    // Assert
    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
    assertThat(response.getBody().getName()).isEqualTo("Оплата подписки");
    assertThat(response.getBody().getAmount()).isEqualByComparingTo(new BigDecimal("299.99"));
}
```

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

### 3.3. When/ThenReturn

```java
// Basic
given(service.findById("id")).willReturn(payment);

// With exception
given(service.findById("nonexistent")).willThrow(ResourceNotFoundException.class);

// With multiple returns
given(service.findAll(pageable))
    .willReturn(Page.empty())
    .willReturn(Page.of(payments));

// With answer
given(service.count()).willAnswer(invocation -> repository.count());

// DoThrow/DoNothing
doThrow(new RuntimeException()).when(service).delete("id");
doNothing().when(service).pause(anyString());
```

### 3.4. Verify

```java
// Verify method was called
verify(service, times(1)).create(any(AutoPaymentCreateRequest.class));

// Verify method was never called
verify(service, never()).delete(anyString());

// Verify with timeout
verify(service, timeout(1000)).executePayment(anyString());

// Verify argument captor
ArgumentCaptor<AutoPayment> captor = ArgumentCaptor.forClass(AutoPayment.class);
verify(repository).save(captor.capture());
AutoPayment saved = captor.getValue();
assertThat(saved.getName()).isEqualTo("Оплата подписки");
```

### 3.5. Argument Matchers

```java
// Any
given(service.findById(anyString())).willReturn(payment);

// Specific value
given(service.findByStatus(eq(ACTIVE))).willReturn(list);

// Custom matcher
given(service.findByAmount(greaterThan(BigDecimal.ZERO))).willReturn(list);

// Captor
ArgumentCaptor<AutoPayment> captor = ArgumentCaptor.forClass(AutoPayment.class);
verify(repository).save(captor.capture());
```

---

### Теория (roadmap)

- [ ] Mockito: @Mock, @InjectMocks, when/thenReturn, verify
- [ ] Test doubles: stub, mock, fake, spy

## 4. Тесты контроллеров (@WebMvcTest)

### 4.1. Создание автоплатежа

```java
@WebMvcTest(AutoPaymentController.class)
class AutoPaymentControllerCreateTest {
    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private AutoPaymentService service;

    @Test
    @DisplayName("Should create auto payment - 201 Created")
    void shouldCreateAutoPayment() throws Exception {
        // Arrange
        String requestJson = """
            {
                "name": "Оплата подписки",
                "amount": 299.99,
                "currency": "RUB",
                "period": "MONTH",
                "dayOfMonth": 15,
                "hourOfDay": 10
            }
            """;

        AutoPaymentResponse response = new AutoPaymentResponse();
        response.setId("550e8400-...");
        response.setName("Оплата подписки");

        given(service.create(any())).willReturn(response);

        // Act & Assert
        mockMvc.perform(post("/api/v1/auto-payments")
                .contentType(MediaType.APPLICATION_JSON)
                .content(requestJson))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.id").isNotEmpty())
            .andExpect(jsonPath("$.name").value("Оплата подписки"))
            .andExpect(header().stringValues("Location", "/api/v1/auto-payments/550e8400-..."));
    }
}
```

### 4.2. Валидация

```java
@Test
@DisplayName("Should return 422 for invalid auto payment")
void shouldReturn422ForInvalidPayment() throws Exception {
    String requestJson = """
        {
            "name": "",
            "amount": 0,
            "currency": "INVALID"
        }
        """;

    mockMvc.perform(post("/api/v1/auto-payments")
            .contentType(MediaType.APPLICATION_JSON)
            .content(requestJson))
        .andExpect(status().isUnprocessableEntity())
        .andExpect(jsonPath("$.status").value(422))
        .andExpect(jsonPath("$.errors").isArray())
        .andExpect(jsonPath("$.errors[0].field").value("name"));
}
```

### 4.3. Получение списка с пагинацией

```java
@Test
@DisplayName("Should return paginated auto payments")
void shouldReturnPaginatedAutoPayments() throws Exception {
    Page<AutoPaymentResponse> page = Page.of(
        List.of(new AutoPaymentResponse()),
        new PageRequest(0, 20, Sort.by("createdAt").descending())
    );
    given(service.findAll(any())).willReturn(page);

    mockMvc.perform(get("/api/v1/auto-payments")
            .param("page", "0")
            .param("size", "20")
            .param("sort", "createdAt:DESC"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.content").isArray())
        .andExpect(jsonPath("$.page.number").value(0))
        .andExpect(jsonPath("$.page.size").value(20))
        .andExpect(jsonPath("$.page.totalElements").value(1));
}
```

---

### Теория (roadmap)

- [ ] @SpringBootTest, @DataJpaTest, @WebMvcTest

## 5. Тесты сервисов (@SpringBootTest + Mockito)

### 5.1. Unit тест сервиса

```java
@ExtendWith(MockitoExtension.class)
class AutoPaymentServiceTest {
    @Mock
    private AutoPaymentRepository repository;

    @Mock
    private ApplicationEventPublisher eventPublisher;

    @InjectMocks
    private AutoPaymentService service;

    @Test
    @DisplayName("Should create auto payment and publish event")
    void shouldCreateAutoPaymentAndPublishEvent() {
        // Arrange
        AutoPaymentCreateRequest request = createValidRequest();
        AutoPayment savedPayment = new AutoPayment();
        savedPayment.setId("550e8400-...");

        given(repository.save(any())).willReturn(savedPayment);

        // Act
        AutoPaymentResponse response = service.create(request);

        // Assert
        assertThat(response.getId()).isEqualTo("550e8400-...");
        verify(repository, times(1)).save(any());
        verify(eventPublisher, times(1)).publishEvent(any(AutoPaymentCreatedEvent.class));
    }

    @Test
    @DisplayName("Should throw exception for non-existent payment")
    void shouldThrowExceptionForNonExistentPayment() {
        given(repository.findById("nonexistent")).willReturn(Optional.empty());

        assertThatThrownBy(() -> service.findById("nonexistent"))
            .isInstanceOf(ResourceNotFoundException.class)
            .hasMessageContaining("AutoPayment not found");
    }
}
```

---

### Теория (roadmap)

- [ ] Mockito: @Mock, @InjectMocks, when/thenReturn, verify
- [ ] Arrange-Act-Assert pattern

## 6. Тесты репозиториев (@DataJpaTest)

### 6.1. Basic tests

```java
@DataJpaTest
class AutoPaymentRepositoryTest {
    @Autowired
    private AutoPaymentRepository repository;

    @Test
    @DisplayName("Should save and find auto payment")
    void shouldSaveAndFindAutoPayment() {
        // Arrange
        AutoPayment payment = new AutoPayment();
        payment.setName("Оплата подписки");
        payment.setAmount(new BigDecimal("299.99"));
        payment.setCurrency("RUB");
        payment.setPeriod(Period.MONTH);
        payment.setStatus(AutoPaymentStatus.ACTIVE);

        // Act
        AutoPayment saved = repository.save(payment);
        Optional<AutoPayment> found = repository.findById(saved.getId());

        // Assert
        assertThat(found).isPresent();
        assertThat(found.get().getName()).isEqualTo("Оплата подписки");
    }

    @Test
    @DisplayName("Should find by status")
    void shouldFindByStatus() {
        repository.save(createPayment(ACTIVE));
        repository.save(createPayment(PAUSED));

        List<AutoPayment> result = repository.findByStatus(ACTIVE);
        assertThat(result).hasSize(1);
    }

    @Test
    @DisplayName("Should find by status and period")
    void shouldFindByStatusAndPeriod() {
        repository.save(createPayment(ACTIVE, MONTH));
        repository.save(createPayment(ACTIVE, WEEK));
        repository.save(createPayment(PAUSED, MONTH));

        List<AutoPayment> result = repository.findByStatusAndPeriod(ACTIVE, MONTH);
        assertThat(result).hasSize(1);
    }
}
```

### 6.2. Specification tests

```java
@Test
@DisplayName("Should find with combined specifications")
void shouldFindWithCombinedSpecifications() {
    repository.save(createPayment(ACTIVE, MONTH, new BigDecimal("299.99")));
    repository.save(createPayment(ACTIVE, WEEK, new BigDecimal("499.99")));
    repository.save(createPayment(PAUSED, MONTH, new BigDecimal("299.99")));

    Specification<AutoPayment> spec = Specification
        .where(hasStatus(ACTIVE))
        .and(hasAmountBetween(new BigDecimal("100"), new BigDecimal("500")));

    Page<AutoPayment> result = repository.findAll(spec, PageRequest.of(0, 10));
    assertThat(result.getTotalElements()).isEqualTo(1);
}
```

---

### Теория (roadmap)

- [ ] @SpringBootTest, @DataJpaTest, @WebMvcTest
- [ ] Test database setup и teardown

## 7. Integration Testing (@SpringBootTest)

### 7.1. Full context test

```java
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class AutoPaymentIntegrationTest {
    @Autowired
    private TestRestTemplate restTemplate;

    @Autowired
    private AutoPaymentRepository repository;

    @Test
    @DisplayName("Full flow: create, find, update, delete")
    void fullFlowTest() {
        // Create
        AutoPaymentResponse created = restTemplate.postForObject(
            "/api/v1/auto-payments", createRequest(), AutoPaymentResponse.class);
        assertThat(created).isNotNull();
        assertThat(created.getId()).isNotNull();

        // Find
        AutoPaymentResponse found = restTemplate.getForObject(
            "/api/v1/auto-payments/{id}", AutoPaymentResponse.class, created.getId());
        assertThat(found.getName()).isEqualTo(created.getName());

        // Update
        restTemplate.put("/api/v1/auto-payments/{id}", updateRequest(), created.getId());

        // Delete
        restTemplate.delete("/api/v1/auto-payments/{id}", created.getId());

        // Verify deleted
        assertThatExceptionOfType(HttpClientErrorException.class)
            .isThrownBy(() -> restTemplate.getForObject(
                "/api/v1/auto-payments/{id}", AutoPaymentResponse.class, created.getId()));
    }
}
```

---

### Теория (roadmap)

- [ ] @SpringBootTest, @DataJpaTest, @WebMvcTest
- [ ] Integration testing с TestRestTemplate / WebTestClient

## 8. Test Containers

### 8.1. PostgreSQL Test Container

```java
@TestConfiguration
@DynamicPropertySource
class TestcontainersConfig {
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16")
        .withDatabaseName("autopayments_test")
        .withUsername("test")
        .withPassword("test");

    @StaticInitBeforeAll
    static void setup() {
        postgres.start();
    }

    @DynamicPropertySource
    static void properties(Supplier<DynamicPropertyRegistry> registry) {
        registry.get().add("spring.datasource.url", postgres::getJdbcUrl);
        registry.get().add("spring.datasource.username", postgres::getUsername);
        registry.get().add("spring.datasource.password", postgres::getPassword);
    }
}
```

### 8.2. Redis Test Container

```java
static RedisContainer redis = new RedisContainer("redis:7-alpine");

@DynamicPropertySource
static void redisProperties(DynamicPropertyRegistry registry) {
    registry.add("spring.data.redis.host", redis::getHost);
    registry.add("spring.data.redis.port", redis::getFirstMappedPort);
}
```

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
