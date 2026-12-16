# Спецификация REST API — Advanced Testing

## Структура файлов проекта

```
com.auto_payments
├── test/
│   ├── mutation/
│   │   └── MutationTestSuite.java     — PIT test suite
│   ├── property/
│   │   ├── AutoPaymentPropertyTest.java — jqwik @Property
│   │   └── Generators.java            — @Provide generators
│   ├── chaos/
│   │   ├── ChaosMonkeyConfig.java     — Chaos engineering
│   │   └── FaultInjectionTest.java    — Fault injection
│   ├── load/
│   │   ├── LoadTestConfig.java        — JMeter/k6 setup
│   │   └── LoadTestScenarios.java     — Baseline, Spike, Soak, Stress
│   ├── benchmark/
│   │   ├── AutoPaymentBenchmark.java  — JMH @Benchmark
│   │   └── BenchmarkState.java        — @State
│   └── util/
│       ├── TestProfileManager.java    — @ActiveProfiles switching
│       └── TestDataGenerator.java     — Property-based data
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
│   └── ChaosController.java           — /api/v1/chaos/*
├── dto/
│   ├── ChaosFaultRequest.java         — DTO fault injection
│   └── LoadTestMetrics.java           — DTO метрик
└── AutoPaymentsApplication.java
```

## 1. Общие сведения

| Параметр         | Значение                                                        |
|------------------|-----------------------------------------------------------------|
| Тема             | Advanced Testing + E2E & Performance                            |
| Подтемы roadmap  | Mutation testing PIT, Property-based testing jqwik, Chaos engineering, Fault injection, Test profiles, Load testing, JMeter, JMH benchmarking |
| Уровень          | Senior Java — продвинутое тестирование                          |

---

### Теория (roadmap)

- [ ] Mutation testing (PIT) — как работает, зачем нужно, почему простое покрытие недостаточно (глубоко)
- [ ] PIT (Pitest) — настройка mutation testing, какие мутации проверять
- [ ] Mutation types — equal, conditional, boolean, numeric мутации
- [ ] Killing mutants — как писать тесты которые убивают мутанты

## 2. Mutation Testing (PIT)

### 2.1. Что такое mutation testing

**Идея:** Внести маленькие мутации (изменения) в код и проверить, уничтожат ли тесты мутировавший код ("убьют мутант").

**Цель:** Высокий mutation score = тесты действительно проверяют логику.

### 2.2. Типы мутаций

| Type               | Мутация                     | Пример                                     |
|--------------------|-----------------------------|--------------------------------------------|
| `CONDITIONALS_BOUNDARY` | `<` → `<=`             | `if (x < 10)` → `if (x <= 10)`            |
| `NEGATE_CONDITIONALS`    | `==` → `!=`            | `if (x == 0)` → `if (x != 0)`             |
| `BOOLEAN_TRUE_FALSE`     | `true` → `false`       | `if (true)` → `if (false)`                |
| `RETURN_VALS`              | `return 1` → `return 0` | `return amount` → `return BigDecimal.ZERO` |
| `INCREMENTS`               | `i++` → `i--`          | `count++` → `count--`                     |
| `METHOD_CALLS`             | Вызов → `return null`  | `repository.save()` → `return null`       |
| `CONSTRUCTORS`             | `new X()` → `null`     | `new BigDecimal()` → `null`               |
| `MATH_INSTR`               | `+` → `-`              | `a + b` → `a - b`                         |

### 2.3. PIT Configuration

```xml
<plugin>
    <groupId>org.pitest</groupId>
    <artifactId>pitest-maven</artifactId>
    <version>1.15.0</version>
    <dependencies>
        <dependency>
            <groupId>org.pitest</groupId>
            <artifactId>pitest-junit5-plugin</artifactId>
            <version>1.2.1</version>
        </dependency>
    </dependencies>
    <configuration>
        <targetClasses>
            <param>com.auto_payments.service.*</param>
            <param>com.auto_payments.aspect.*</param>
        </targetClasses>
        <targetTests>
            <param>com.auto_payments.*Test</param>
        </targetTests>
        <mutationThreshold>70</mutationThreshold>
        <coverageThreshold>80</coverageThreshold>
        <exportLineCoverage>true</exportLineCoverage>
        <withHistory>true</withHistory>
    </configuration>
</plugin>
```

### 2.4. Mutation Score

| Score   | Оценка         | Действие                              |
|---------|----------------|---------------------------------------|
| 90%+    | Отлично        | —                                     |
| 70-90%  | Хорошо         | Улучшать слабые места                  |
| 50-70%  | Средне         | Добавить тесты для критических путей  |
| < 50%   | Плохо          | Пересмотреть стратегию тестирования   |

### 2.5. Killing Mutants

**Пример:**

```java
// Code under test
public BigDecimal calculateTotal(BigDecimal amount, BigDecimal tax) {
    return amount.add(tax);
}

// Test that KILLS the mutant (MATH_INSTR: + → -)
@Test
void shouldCalculateTotal() {
    BigDecimal result = service.calculateTotal(new BigDecimal("100"), new BigDecimal("10"));
    assertThat(result).isEqualByComparingTo(new BigDecimal("110"));
}
```

---

### Теория (roadmap)

- [ ] Property-based testing — что это такое, чем отличается от example-based testing (глубоко)
- [ ] jqwik — property tests, генераторы данных, арбитры
- [ ] Generators — генерация тестовых данных, custom generators
- [ ] Shrinking — как jqwik находит минимальный контрпример

## 3. Property-Based Testing (jqwik)

### 3.1. Что такое property-based testing

**Example-based:** Один конкретный input → один expected output.

```java
@Test
void shouldSumTwoNumbers() {
    assertThat(add(2, 3)).isEqualTo(5);
}
```

**Property-based:** Свойство (инвариант) должно выполняться для ВСЕХ сгенерированных inputs.

```java
@Property
void shouldBeCommutative(@ForAll("numbers") int a, @ForAll("numbers") int b) {
    assertThat(add(a, b)).isEqualTo(add(b, a));
}
```

### 3.2. jqwik Configuration

```xml
<dependency>
    <groupId>net.jqwik</groupId>
    <artifactId>jqwik</artifactId>
    <version>1.8.0</version>
    <scope>test</scope>
</dependency>
```

### 3.3. Generators

```java
@Provide
IntGenerator positiveIntegers() {
    return IntGenerator.integers().greaterThan(0);
}

@Provide
Arbitrary<BigDecimal> positiveAmounts() {
    return Arbitrary.of(() -> new BigDecimal(new Random().nextInt(10000) + 1)
        .divide(BigDecimal.valueOf(100)));
}

@Provide
Arbitrary<String> nonEmptyStrings() {
    return Arbitraries.strings().alpha().minLength(1).maxLength(100);
}
```

### 3.4. Property Examples

```java
@Property(tries = 100)
void shouldNotDecreaseWhenAddingPositive(@ForAll("positiveAmounts") BigDecimal a,
                                          @ForAll("positiveAmounts") BigDecimal b) {
    BigDecimal sum = a.add(b);
    assertThat(sum.compareTo(a)).isGreaterThanOrEqualTo(0);
    assertThat(sum.compareTo(b)).isGreaterThanOrEqualTo(0);
}

@Property
void stringConcatShouldContainOriginal(@ForAll String s) {
    String result = s + "suffix";
    assertThat(result).contains(s);
}

@Property
void listSizeShouldBeConsistent(@ForAll List<Integer> list) {
    assertThat(list.size()).isGreaterThanOrEqualTo(0);
    assertThat(list).hasSize(list.size());
}
```

### 3.5. Shrinking

**jqwik автоматически находит минимальный контрпример при провале теста:**

```
FAIL: Property test failed
  Falsifying example: add(-1000000, 1000000) = 0  // original large values
  Shrinking to: add(-1000, 1000) = 0
  Shrinking to: add(-10, 10) = 0
  Shrinking to: add(-1, 1) = 0  // minimal counterexample
```

---

### Теория (roadmap)

- [ ] Chaos engineering — принципы, зачем нужно
- [ ] Chaos testing best practices — безопасный chaos testing
- [ ] Chaos Monkey — имитация случайных сбоев

## 4. Chaos Engineering

### 4.1. Chaos Monkey

**Идея:** Имитировать случайные сбои для проверки устойчивости системы.

| Тип сбоя               | Описание                                      |
|------------------------|-----------------------------------------------|
| `KILL`                 | Уничтожить экземпляр сервиса                  |
| `LATENCY`              | Добавить задержку в HTTP вызовы               |
| `ERROR`                | Вернуть ошибку для определённых запросов       |
| `NETWORK`              | Разорвать сетевое соединение                   |

### 4.2. Chaos Engineering Principles

| Принцип                | Описание                                      |
|------------------------|-----------------------------------------------|
| Build a steady state   | Определить нормальное поведение               |
| Vary real events       | Имитировать события продакшена                |
| Run in production      | Тестировать в production (с осторожностью)    |
| Always restart         | Иметь plan для восстановления                 |
| Automate continuously  | Автоматизировать chaos testing                |

### 4.3. Chaos Testing Best Practices

| Практика                 | Описание                                      |
|--------------------------|-----------------------------------------------|
| Start small              | Начать с latency, затем error injection       |
| Monitor everything       | Мониторинг во время chaos testing             |
| Set blast radius limits  | Ограничить зону воздействия                   |
| Have rollback plan       | Plan для быстрого отката                      |
| Run during low traffic   | Тестировать в период низкой нагрузки          |
| Document everything      | Документировать результаты                    |

---

### Теория (roadmap)

- [ ] Fault injection — внедрение ошибок для тестирования

## 5. Fault Injection

### 5.1. Types of Faults

| Fault                    | Описание                                      |
|--------------------------|-----------------------------------------------|
| `Connection timeout`     | Таймаут подключения к БД                      |
| `Connection refused`     | Отказ подключения                             |
| `Null response`          | Пустой ответ от сервиса                       |
| `Slow response`          | Замедленный ответ                             |
| `Invalid JSON`           | Неверный формат ответа                        |
| `Database error`         | Ошибка выполнения SQL                         |

### 5.2. Fault Injection в тестах

```java
@Test
void shouldHandleDatabaseTimeout() {
    // Inject timeout fault
    given(repository.save(any()))
        .willThrow(new TimeoutException("Database timeout"));

    // Act
    assertThatThrownBy(() -> service.create(request))
        .isInstanceOf(RuntimeException.class)
        .hasMessageContaining("Database timeout");
}

@Test
void shouldHandleServiceUnavailable() {
    // Inject 503 fault
    given(restTemplate.postForEntity(anyString(), any(), eq(AutoPaymentResponse.class)))
        .willThrow(new RestClientException("Service unavailable"));

    // Act
    assertThatThrownBy(() -> service.callExternalService())
        .isInstanceOf(RestClientException.class);
}
```

---

### Теория (roadmap)

- [ ] Test profiles — переключение между H2, Testcontainers, real DB

## 6. Test Profiles

### 6.1. Profile switching

| Profile    | Database     | Redis  | RabbitMQ | Описание                      |
|------------|--------------|--------|----------|-------------------------------|
| `test-h2`  | H2           | In-mem | In-mem   | Быстрые unit-тесты           |
| `test-tc`  | Testcontainers | TC   | TC       | Интеграционные тесты         |
| `test-embedded` | H2       | Embedded | Embedded | Без внешних зависимостей    |

### 6.2. @ActiveProfiles

```java
@SpringBootTest
@ActiveProfiles("test-h2")
class AutoPaymentServiceUnitTest { ... }

@SpringBootTest
@ActiveProfiles("test-tc")
class AutoPaymentServiceIntegrationTest { ... }
```

---

### Теория (roadmap)

- [ ] JMeter / k6 для load testing
- [ ] Load testing strategies — spike testing, stress testing, soak testing
- [ ] Load testing metrics — RPS, latency (p95, p99), throughput, error rate, percentiles

## 7. Load Testing

### 7.1. JMeter

**Сценарии:**

| Сценарий              | Description                                     |
|-----------------------|-------------------------------------------------|
| `baseline`            | Базовая нагрузка (10 RPS)                        |
| `load`                | Обычная нагрузка (100 RPS)                       |
| `spike`               | Резкий скачок (100 → 1000 RPS)                  |
| `soak`                | Длительная нагрузка (100 RPS, 1 hour)           |
| `stress`              | Превышение лимита (1000+ RPS)                   |

### 7.2. JMeter Metrics

| Метрика              | Описание                                      | Хорошее значение      |
|----------------------|-----------------------------------------------|-----------------------|
| `RPS`                | Запросов в секунду                            | Настраивается         |
| `Latency (avg)`      | Среднее время ответа                          | < 200 ms              |
| `Latency (p95)`      | 95-й перцентиль                               | < 500 ms              |
| `Latency (p99)`      | 99-й перцентиль                               | < 1000 ms             |
| `Throughput`         | Пропускная способность                        | Максимальная          |
| `Error rate`         | Процент ошибок                                | < 0.1%                |
| `CPU usage`          | Загрузка CPU                                  | < 80%                 |
| `Memory usage`       | Использование памяти                          | < 80%                 |

---

### Теория (roadmap)

- [ ] Benchmarking с JMH (Java Microbenchmark Harness)

## 8. JMH Benchmarking

### 8.1. JMH Configuration

```xml
<plugin>
    <groupId>org.openjdk.jmh</groupId>
    <artifactId>jmh-maven-plugin</artifactId>
    <version>1.37</version>
</plugin>
```

### 8.2. Benchmark Examples

```java
@BenchmarkMode(Mode.Throughput)
@OutputTimeUnit(TimeUnit.MILLISECONDS)
@Warmup(iterations = 3, time = 5)
@Measurement(iterations = 5, time = 10)
@Fork(1)
public class AutoPaymentBenchmark {

    @Benchmark
    public void testCreateAutoPayment(BenchmarkState state) {
        state.service.create(state.request);
    }

    @Benchmark
    public void testFindById(BenchmarkState state) {
        state.service.findById(state.paymentId);
    }

    @Benchmark
    public void testSerializeToJson(BenchmarkState state) {
        state.jsonSerializer.serialize(state.payment);
    }

    @State(Scope.Thread)
    public static class BenchmarkState {
        private AutoPaymentService service;
        private AutoPaymentCreateRequest request;
        private String paymentId;
        private AutoPayment payment;
        private JsonSerializer jsonSerializer;

        @Setup
        public void setup() {
            service = new AutoPaymentService();
            request = new AutoPaymentCreateRequest();
            request.setName("Оплата подписки");
            request.setAmount(new BigDecimal("299.99"));
            request.setCurrency("RUB");
            request.setPeriod("MONTH");
            request.setDayOfMonth(15);
            request.setHourOfDay(10);
            paymentId = "550e8400-e29b-41d4-a716-446655440000";
            payment = new AutoPayment();
            payment.setId(paymentId);
            payment.setName("Оплата подписки");
            payment.setAmount(new BigDecimal("299.99"));
            jsonSerializer = new JsonSerializer();
        }
    }
}
```

---

### Теория (roadmap)

- [ ] Load testing strategies — spike testing, stress testing, soak testing (продолжение)
- [ ] Baseline, load, spike, soak, stress сценарии
- [ ] Load testing metrics — RPS, latency (p95, p99), throughput, error rate, percentiles (продолжение)

## 9. Performance Testing Strategies

### 9.1. Baseline, Load, Spike, Soak, Stress

| Strategy   | Описание                                      | Целевая метрика                       |
|------------|-----------------------------------------------|---------------------------------------|
| `Baseline` | Минимальная нагрузка (1-5 RPS)                | Базовая latency, CPU, memory          |
| `Load`     | Ожидаемая нагрузка (100 RPS)                  | All metrics within SLA                |
| `Spike`    | Резкий скачок нагрузки                        | System recovers after spike           |
| `Soak`     | Длительная нагрузка (1-4 hours)               | No memory leaks, stable latency       |
| `Stress`   | Превышение лимита (10x expected)              | Graceful degradation, no crashes      |

### 9.2. Load Testing Metrics

| Metric                   | Description                              | Target              |
|--------------------------|------------------------------------------|---------------------|
| `RPS`                    | Requests per second                      | ≥ 100               |
| `Latency p95`            | 95th percentile latency                  | ≤ 500 ms            |
| `Latency p99`            | 99th percentile latency                  | ≤ 1000 ms           |
| `Throughput`             | Successful requests per second           | ≥ 95% of RPS        |
| `Error rate`             | Percentage of failed requests            | ≤ 0.1%              |
| `CPU utilization`        | Average CPU usage                        | ≤ 80%               |
| `Memory utilization`     | Average memory usage                     | ≤ 80%               |
| `Connection pool usage`  | Active connections                       | ≤ 80% of max        |

---

### Теория (roadmap)

## 10. HTTP-статусы (сводка)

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
