# Карта спецификаций — Roadmap

## Связь спецификаций с roadmap-data.json

| # | Спецификация | Категория roadmap | Подтемы | Статус |
|---|-------------|-------------------|---------|--------|
| 1 | `01-spec-rest-api-01.md` | rest-api → REST Fundamentals | REST architectural constraints, HTTP methods, HTTP status codes, Resource naming conventions, Idempotency, Versioning API | ✅ created |
| 2 | `02-spec-spring-core-01.md` | spring → Spring Core | IoC, DI, Bean lifecycle, @Component/@Service/@Repository, @Configuration/@Bean, @Autowired/@Qualifier/@Primary, AOP, SpEL, Event-driven | ✅ created |
| 3 | `03-spec-spring-mvc-01.md` | spring → Spring MVC, rest-api → REST Fundamentals | DispatcherServlet, @RestController, @GetMapping/@PostMapping, @RequestBody/@PathVariable, Validation, Exception handling, CORS, Content negotiation, HTTP methods, Status codes | ✅ created |
| 4 | `04-spec-spring-data-jpa-01.md` | spring → Spring Data JPA, databases → SQL (PostgreSQL) | @Entity, @Table, @Id, @GeneratedValue, @OneToMany/@ManyToOne, Fetch types, @Transactional, Pagination, @Query, Dirty checking, Optimistic locking, JPA lifecycle, Cascade types | ✅ created |
| 5 | `05-spec-spring-boot-01.md` | spring → Spring Boot | Profiles, Starters, application.yml, Externalized config, Auto-configuration, DevTools, Embedded servers, Actuator, Spring Boot Test | ✅ created |
| 6 | `06-spec-database-advanced-01.md` | databases → PostgreSQL Advanced, Database Patterns | EXPLAIN ANALYZE, N+1 problem, @EntityGraph, JOIN FETCH, Connection pooling tuning, Query optimization, Repository pattern, Specification pattern, Unit of Work, Query caching | ✅ created |
| 7 | `07-spec-testing-01.md` | testing → Unit Testing, Integration Testing | JUnit 5, Mockito, Arrange-Act-Assert, Test doubles, @SpringBootTest, @DataJpaTest, @WebMvcTest, Test containers, Embedded servers | ✅ created |
| 8 | `08-spec-scheduling-resilience-01.md` | spring → Scheduling & Resilience | @EnableScheduling, cron expressions, Scheduling pool size, Resilience4j (circuit breaker, rate limiter, retry, bulkhead), Graceful degradation | ✅ created |
| 9 | `09-spec-security-01.md` | security → Auth & Crypto, Spring Security | JWT, OAuth 2.0, PasswordEncoder, UserDetailsService, SecurityFilterChain, CORS/CSRF, Security headers, RBAC/ABAC, @PreAuthorize | ✅ created |
| 10 | `10-spec-caching-performance-01.md` | performance → Application Performance, databases → Redis Deep Dive | Caching L1/L2/Redis, Async processing, Connection pooling, Lazy vs Eager loading, Batch processing, Compression, Redis TTL, Pub/Sub | ✅ created |
| 11 | `11-spec-message-brokers-01.md` | message-brokers → RabbitMQ, Messaging Patterns | Exchange types, Queues, bindings, routing keys, Spring AMQP, Publisher confirms, Message persistence, Dead letter queues, Event-driven architecture, Outbox pattern | ✅ created |
| 12 | `12-spec-microservices-01.md` | microservices → Architecture, API Gateway & Resilience | API Gateway, Service discovery, Circuit breaker, Load balancing, Distributed tracing, Configuration management, Service-to-service auth, Context propagation, Rate limiting | ✅ created |
| 13 | `13-spec-nosql-redis-01.md` | databases → NoSQL, Redis Deep Dive | Redis data types, TTL, Pub/Sub, Streams, Persistence RDB/AOF, Clustering, Spring Data Redis, Lettuce vs Jedis, CAP theorem, MongoDB basics | ✅ created |
| 14 | `14-spec-advanced-testing-01.md` | testing → Advanced Testing, E2E & Performance | Mutation testing PIT, Property-based testing jqwik, Chaos engineering, Fault injection, Test profiles, Load testing, JMeter, JMH benchmarking | ✅ created |
| 15 | `15-spec-build-cicd-01.md` | build-cicd → Build Tools, CI/CD, Code Quality | Maven lifecycle, plugins, multi-module, profiles, GitHub Actions, Docker build/push, SonarQube, Checkstyle, OWASP Dependency-Check | ✅ created |
| 16 | `16-spec-advanced-reactive-01.md` | advanced → Reactive Programming, Native & GraalVM | Spring WebFlux, Project Reactor (Mono/Flux), Backpressure, Schedulers, Native compilation, Performance characteristics | ✅ created |
| 17 | `17-spec-system-design-01.md` | soft-skills → System Design, Communication | Requirements gathering, Building scalable systems, Trade-off analysis, Data modeling at scale, Technical writing (RFC, ADR) | ✅ created |

## Порядок изучения

Рекомендуемый порядок прохождения (от простого к сложному):

1. **Stage 1:** REST API (базовый) → `01-spec-rest-api-01.md`
2. **Stage 2:** Spring Core → `02-spec-spring-core-01.md`
3. **Stage 3:** Spring MVC + REST API → `03-spec-spring-mvc-01.md`
4. **Stage 4:** Spring Data JPA → `04-spec-spring-data-jpa-01.md`
5. **Stage 5:** Spring Boot → `05-spec-spring-boot-01.md`
6. **Stage 6:** PostgreSQL Advanced → `06-spec-database-advanced-01.md`
7. **Stage 7:** Testing → `07-spec-testing-01.md`
8. **Stage 8:** Scheduling & Resilience → `08-spec-scheduling-resilience-01.md`
9. **Stage 9:** Security → `09-spec-security-01.md`
10. **Stage 10:** Caching & Performance → `10-spec-caching-performance-01.md`
11. **Stage 11:** Message Brokers → `11-spec-message-brokers-01.md`
12. **Stage 12:** Microservices → `12-spec-microservices-01.md`
13. **Stage 13:** NoSQL & Redis → `13-spec-nosql-redis-01.md`
14. **Stage 14:** Advanced Testing → `14-spec-advanced-testing-01.md`
15. **Stage 15:** Build & CI/CD → `15-spec-build-cicd-01.md`
16. **Stage 16:** Advanced (Reactive + GraalVM) → `16-spec-advanced-reactive-01.md`
17. **Stage 17:** System Design → `17-spec-system-design-01.md`
