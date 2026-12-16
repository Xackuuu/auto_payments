# Спецификация REST API — Build & CI/CD

## Структура файлов проекта

```
auto_payments/
├── pom.xml                              — Parent POM
├── auto-payments-api/
│   ├── pom.xml                          — API module
│   └── src/main/java/com/auto_payments/
│       ├── dto/                         — DTO классы
│       ├── exception/                   — Исключения
│       └── model/                       — Сущности
├── auto-payments-service/
│   ├── pom.xml                          — Service module
│   └── src/main/java/com/auto_payments/
│       ├── service/                     — Бизнес-логика
│       ├── repository/                  — Репозитории
│       └── aspect/                      — AOP
├── auto-payments-web/
│   ├── pom.xml                          — Web module
│   └── src/main/java/com/auto_payments/
│       ├── controller/                  — REST контроллеры
│       ├── config/                      — Конфигурация
│       └── filter/                      — Filters
├── auto-payments-tests/
│   ├── pom.xml                          — Test utilities
│   └── src/test/java/                   — Тесты
├── .github/
│   └── workflows/
│       └── ci-cd.yml                    — GitHub Actions workflow
├── docker/
│   ├── Dockerfile                       — Multi-stage build
│   └── docker-compose.yml               — Local services
├── k8s/
│   ├── deployment.yaml                  — Kubernetes deployment
│   ├── service.yaml                     — Kubernetes service
│   └── hpa.yaml                         — Horizontal Pod Autoscaler
├── scripts/
│   ├── build.sh                         — Build script
│   ├── deploy.sh                        — Deploy script
│   └── rollback.sh                      — Rollback script
└── docs/
    ├── sonar-config.json                — SonarQube config
    └── checkstyle-config.xml            — Checkstyle rules
```

## 1. Общие сведения

| Параметр         | Значение                                                        |
|------------------|-----------------------------------------------------------------|
| Тема             | Build & CI/CD                                                   |
| Подтемы roadmap  | Maven lifecycle, plugins, multi-module, profiles, GitHub Actions, Docker build/push, SonarQube, Checkstyle, OWASP Dependency-Check |
| Уровень          | Senior Java — DevOps практики                                   |

---

### Теория (roadmap)

- [ ] Maven: lifecycle, plugins, multi-module projects, dependency management (глубоко)
- [ ] Build profiles и environments
- [ ] Dependency management strategies

## 2. Maven

### 2.1. Maven Lifecycle

```
validate → compile → test → package → verify → install → deploy
```

| Phase        | Описание                                      |
|--------------|-----------------------------------------------|
| `validate`   | Проверка корректности проекта                 |
| `compile`    | Компиляция исходного кода                     |
| `test`       | Запуск тестов                                 |
| `package`    | Создание JAR/WAR артефакта                    |
| `verify`     | Проверка результатов интеграционных тестов    |
| `install`    | Установка в local repository (~/.m2)          |
| `deploy`     | Развёртывание в remote repository             |

### 2.2. Maven Plugins

| Plugin                         | Назначение                                      |
|--------------------------------|-------------------------------------------------|
| `maven-compiler-plugin`        | Компиляция Java кода                            |
| `maven-surefire-plugin`        | Запуск JUnit тестов                             |
| `maven-failsafe-plugin`        | Запуск интеграционных тестов                    |
| `maven-jar-plugin`             | Создание JAR файла                              |
| `spring-boot-maven-plugin`     | Создание executable JAR                         |
| `maven-checkstyle-plugin`      | Проверка стиля кода                             |
| `sonar-maven-plugin`           | Интеграция с SonarQube                          |
| `owasp-dependency-check`       | Проверка уязвимостей зависимостей               |
| `jacoco-maven-plugin`          | Coverage reporting                              |
| `pitest-maven`                 | Mutation testing                                |

### 2.3. Multi-Module Project

```
auto_payments/
├── pom.xml                    (parent POM)
├── auto-payments-api/         (DTO, exceptions)
├── auto-payments-service/     (business logic)
├── auto-payments-web/         (controllers, config)
└── auto-payments-tests/       (test utilities)
```

**Parent POM:**

```xml
<modules>
    <module>auto-payments-api</module>
    <module>auto-payments-service</module>
    <module>auto-payments-web</module>
    <module>auto-payments-tests</module>
</modules>

<dependencyManagement>
    <dependencies>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-dependencies</artifactId>
            <version>4.2.0</version>
            <type>pom</type>
            <scope>import</scope>
        </dependency>
    </dependencies>
</dependencyManagement>
```

### 2.4. Build Profiles

| Profile  | Назначение                                      | Активация                              |
|----------|-------------------------------------------------|----------------------------------------|
| `dev`    | Локальная разработка                            | `mvn package -Pdev`                   |
| `test`   | CI тестирование                                 | `mvn package -Ptest`                  |
| `prod`   | Production build                                | `mvn package -Pprod`                  |
| `ci`     | CI pipeline                                     | `CI=true` environment variable        |

### 2.5. Dependency Management

```xml
<dependencyManagement>
    <dependencies>
        <!-- BOM для управления версиями -->
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-dependencies</artifactId>
            <version>4.2.0</version>
            <type>pom</type>
            <scope>import</scope>
        </dependency>
        <!-- Версии для внешних зависимостей -->
        <dependency>
            <groupId>io.github.resilience4j</groupId>
            <artifactId>resilience4j-bom</artifactId>
            <version>2.2.0</version>
            <type>pom</type>
            <scope>import</scope>
        </dependency>
    </dependencies>
</dependencyManagement>
```

---

### Теория (roadmap)

- [ ] SonarQube / SonarCloud
- [ ] Checkstyle, PMD, SpotBugs
- [ ] OWASP Dependency-Check
- [ ] Code review best practices

## 3. Code Quality

### 3.1. SonarQube

**Integration:**

```xml
<plugin>
    <groupId>org.sonarsource.scanner.maven</groupId>
    <artifactId>sonar-maven-plugin</artifactId>
    <version>3.10.0.2594</version>
</plugin>
```

**Configuration:**

```xml
<properties>
    <sonar.projectKey>auto_payments</sonar.projectKey>
    <sonar.organization>my-org</sonar.organization>
    <sonar.host.url>https://sonarqube.example.com</sonar.host.url>
    <sonar.sources>src/main/java</sonar.sources>
    <sonar.tests>src/test/java</sonar.tests>
    <sonar.java.coveragePlugin>jacoco</sonar.java.coveragePlugin>
    <sonar.coverage.exclusions>**/*Config.java,**/*Application.java</sonar.coverage.exclusions>
    <sonar.qualitygate.wait>true</sonar.qualitygate.wait>
</properties>
```

**Quality Gate:**

| Metric               | Threshold | Описание                              |
|----------------------|-----------|---------------------------------------|
| Code coverage        | ≥ 80%     | Покрытие тестами                      |
| Code smells          | ≤ 10      | Количество code smells                |
| Bugs                 | 0         | Количество багов                      |
| Vulnerabilities      | 0         | Количество уязвимостей                |
| Duplicated lines     | ≤ 3%      | Процент дублирования кода             |

### 3.2. Checkstyle

**Configuration:**

```xml
<plugin>
    <groupId>org.apache.maven.plugins</groupId>
    <artifactId>maven-checkstyle-plugin</artifactId>
    <version>3.3.1</version>
    <configuration>
        <configLocation>google_checks.xml</configLocation>
        <failsOnError>true</failsOnError>
        <consoleOutput>true</consoleOutput>
    </configuration>
</plugin>
```

**Rules:**

| Rule                     | Severity | Описание                              |
|--------------------------|----------|---------------------------------------|
| `Indentation`            | Error    | Отступы 4 spaces                      |
| `LineLength`             | Warning  | Макс. 120 символов                    |
| `UpperEll`               | Error    | `Long` literals: `1L` not `1l`        |
| `AvoidStarImport`        | Error    | No wildcard imports                   |
| `MissingJavadocMethod`   | Warning  | Javadoc для public методов            |
| `RegexpSinglelineJava`   | Error    | No `e.printStackTrace()`             |

### 3.3. OWASP Dependency-Check

**Configuration:**

```xml
<plugin>
    <groupId>org.owasp</groupId>
    <artifactId>dependency-check-maven</artifactId>
    <version>9.1.0</version>
    <configuration>
        <failBuildOnCVSS>7</failBuildOnCVSS>
        <suppressionFiles>suppressions.xml</suppressionFiles>
        <failOnError>true</failOnError>
    </configuration>
</plugin>
```

**CVSS Threshold:**

| CVSS   | Severity | Действие                              |
|--------|----------|---------------------------------------|
| 0-3.9  | Low      | Ignore                                |
| 4.0-6.9| Medium   | Review                                |
| 7.0-8.9| High     | **Build fails** (threshold: 7)        |
| 9.0-10 | Critical | **Build fails**                       |

---

### Теория (roadmap)

- [ ] GitHub Actions (практика)
- [ ] Docker build и push в pipeline
- [ ] Artifact management (Nexus, Artifactory)
- [ ] Rollback strategies

## 4. CI/CD — GitHub Actions

### 4.1. Pipeline Stages

```
Code Push → Build → Test → Code Quality → Package → Deploy
```

### 4.2. GitHub Actions Workflow

```yaml
name: Auto Payments CI/CD

on:
  push:
    branches: [main, develop]
  pull_request:
    branches: [main]

jobs:
  build:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4

      - name: Set up JDK 21
        uses: actions/setup-java@v4
        with:
          java-version: '21'
          distribution: 'temurin'
          cache: maven

      - name: Build with Maven
        run: mvn clean compile -B

      - name: Run Unit Tests
        run: mvn test -B

      - name: Run Integration Tests
        run: mvn verify -Ptest -B

      - name: Code Coverage (JaCoCo)
        run: mvn jacoco:report -B

      - name: SonarQube Analysis
        uses: sonarqube-community/sonarqube-scan-action@v2
        env:
          SONAR_TOKEN: ${{ secrets.SONAR_TOKEN }}

      - name: OWASP Dependency Check
        run: mvn dependency-check:check -B

      - name: Checkstyle
        run: mvn checkstyle:check -B

  package:
    needs: build
    runs-on: ubuntu-latest
    if: github.ref == 'refs/heads/main'
    steps:
      - uses: actions/checkout@v4

      - name: Set up JDK 21
        uses: actions/setup-java@v4
        with:
          java-version: '21'
          distribution: 'temurin'
          cache: maven

      - name: Package with Maven
        run: mvn package -Pprod -DskipTests -B

      - name: Build Docker Image
        run: docker build -t auto-payments:${{ github.sha }} .

      - name: Push to Registry
        run: |
          docker tag auto-payments:${{ github.sha }} registry.example.com/auto-payments:${{ github.sha }}
          docker push registry.example.com/auto-payments:${{ github.sha }}

  deploy:
    needs: package
    runs-on: ubuntu-latest
    if: github.ref == 'refs/heads/main'
    steps:
      - name: Deploy to Production
        run: |
          echo "Deploying auto-payments:${{ github.sha }}"
          # kubectl apply -f k8s/deployment.yaml
          # docker-compose pull && docker-compose up -d
```

---

### Теория (roadmap)

- [ ] Docker build и push в pipeline (практика)

## 5. Docker

### 5.1. Dockerfile

```dockerfile
# Build stage
FROM eclipse-temurin:21-jdk-alpine AS build
WORKDIR /app
COPY pom.xml .
COPY src ./src
RUN mvn clean package -DskipTests -Pprod

# Runtime stage
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app

RUN addgroup --system appgroup && adduser --system --ingroup appgroup appuser
USER appuser

COPY --from=build /app/target/*.jar app.jar

EXPOSE 8080

HEALTHCHECK --interval=30s --timeout=3s --start-period=60s --retries=3 \
  CMD wget -qO- http://localhost:8080/actuator/health | grep '"status":"UP"' || exit 1

ENTRYPOINT ["java", "-jar", "app.jar"]
```

### 5.2. docker-compose.yml

```yaml
services:
  app:
    image: auto-payments:latest
    ports:
      - "8080:8080"
    environment:
      - SPRING_PROFILES_ACTIVE=prod
      - DB_URL=jdbc:postgresql://db:5432/autopayments
      - DB_USERNAME=postgres
      - DB_PASSWORD=postgres
      - REDIS_HOST=redis
      - REDIS_PORT=6379
      - RABBITMQ_HOST=rabbitmq
      - RABBITMQ_PORT=5672
    depends_on:
      db:
        condition: service_healthy
      redis:
        condition: service_started
      rabbitmq:
        condition: service_started

  db:
    image: postgres:16
    environment:
      POSTGRES_DB: autopayments
      POSTGRES_USER: postgres
      POSTGRES_PASSWORD: postgres
    ports:
      - "5432:5432"
    volumes:
      - pgdata:/var/lib/postgresql/data
    healthcheck:
      test: ["CMD-SHELL", "pg_isready -U postgres"]
      interval: 10s
      timeout: 5s
      retries: 5

  redis:
    image: redis:7-alpine
    ports:
      - "6379:6379"

  rabbitmq:
    image: rabbitmq:3-management-alpine
    ports:
      - "5672:5672"
      - "15672:15672"
    environment:
      RABBITMQ_DEFAULT_USER: guest
      RABBITMQ_DEFAULT_PASS: guest

volumes:
  pgdata:
```

---

### Теория (roadmap)

- [ ] Rollback strategies (Blue-Green, Canary deployment)

## 6. Rollback Strategies

### 6.1. Blue-Green Deployment

```
Blue (current) ──→ Production
Green (new)   ──→ Staging

Switch traffic: Blue → Green
Rollback: Green → Blue
```

### 6.2. Canary Deployment

```
10% traffic → New version
25% traffic → New version (if healthy)
50% traffic → New version
100% traffic → New version
```

### 6.3. Rollback Triggers

| Trigger                    | Action                                  |
|----------------------------|-----------------------------------------|
| Error rate > 1%            | Automatic rollback                      |
| Latency p99 > 2s           | Automatic rollback                      |
| Health check failures      | Automatic rollback                      |
| Deployment timeout > 5 min | Manual review required                  |

---

### Теория (roadmap)

- [ ] Image tags — управление тегами (latest, semver, SHA)

## 7. Image Tags

| Tag          | Описание                                      |
|--------------|-----------------------------------------------|
| `latest`     | Последняя версия (не для production)          |
| `semver`     | Версия по semver (1.0.0, 1.1.0)              |
| `sha`        | Git commit SHA (a1b2c3d)                      |
| `branch`     | Имя ветки (main, develop)                    |

**Рекомендация для production:** `sha` tag.

---

### Теория (roadmap)

- [ ] Artifact management (Nexus, Artifactory) (практика)

## 8. Artifact Management

| Tool         | URL                              | Описание                              |
|--------------|----------------------------------|---------------------------------------|
| Nexus        | `http://nexus:8081`             | Maven repository manager              |
| Artifactory  | `http://artifactory:8081`       | Artifact repository manager           |
| GitHub Packages | `https://npm.pkg.github.com` | Package registry                      |

---

### Теория (roadmap)

## 9. HTTP-статусы (сводка)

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
