# Спецификация REST API — Security (Auth & Crypto)

## Структура файлов проекта

```
com.auto_payments
├── config/
│   ├── SecurityConfig.java            — SecurityFilterChain, @EnableWebSecurity
│   ├── JwtFilter.java                 — JWT authentication filter
│   └── CorsConfig.java                — CORS configuration
├── security/
│   ├── JwtTokenProvider.java          — JWT generation/validation
│   ├── PasswordEncoderConfig.java     — BCryptPasswordEncoder
│   └── SecurityUtils.java             — Utility methods
├── service/
│   ├── AppUserDetailsService.java     — UserDetailsService
│   └── AuthService.java               — Authentication service
├── model/
│   ├── AppUser.java                   — сущность пользователя
│   ├── Role.java                      — enum ролей
│   └── AutoPayment.java
├── repository/
│   ├── UserRepository.java            — JpaRepository<User>
│   └── AutoPaymentRepository.java
├── controller/
│   ├── AuthController.java            — POST /api/v1/auth/*
│   └── AutoPaymentController.java
├── dto/
│   ├── LoginRequest.java              — DTO входа
│   ├── TokenResponse.java             — DTO ответа с JWT
│   ├── RefreshTokenRequest.java       — DTO refresh token
│   └── JwtClaims.java                 — JWT claims
├── exception/
│   ├── InvalidJwtException.java
│   └── UnauthorizedException.java
└── AutoPaymentsApplication.java
```

## 1. Общие сведения

### Теория (roadmap)

- [ ] Authentication vs Authorization
- [ ] JWT structure, signing, validation
- [ ] OAuth 2.0 flows (Authorization Code, Client Credentials, PKCE)

| Параметр         | Значение                                                        |
|------------------|-----------------------------------------------------------------|
| Тема             | Security — Auth & Crypto                                        |
| Подтемы roadmap  | JWT, OAuth 2.0, PasswordEncoder, UserDetailsService, SecurityFilterChain, CORS/CSRF, Security headers, RBAC/ABAC, @PreAuthorize |
| Уровень          | Senior Java — аутентификация и авторизация                      |

---

## 2. Authentication vs Authorization

| Понятие           | Описание                                      | Механизм                          |
|-------------------|-----------------------------------------------|-----------------------------------|
| Authentication    | Кто вы? (идентификация)                       | JWT token, username/password      |
| Authorization     | Что вам разрешено? (права доступа)            | RBAC (roles), ABAC (attributes)   |

---

### Теория (roadmap)

- [ ] JWT structure, signing, validation (глубоко)
- [ ] Hashing algorithms (bcrypt, scrypt, Argon2)

## 3. JWT (JSON Web Tokens)

### 3.1. Структура JWT

```
eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJzdWIiOiIxMjM0NTY3ODkwIiwibmFtZSI6IkpvaG4gRG9lIiwiaWF0IjoxNTE2MjM5MDIyLCJyb2xlcyI6WyJVU0VSLCBBRE1JTiJdLCJleHAiOjE3MDAwMDAwMDB9.SflKxwRJSMeKKF2QT4fwpMeJf36POk6yJV_adQssw5c
```

| Часть              | Описание                                      |
|--------------------|-----------------------------------------------|
| `Header`           | Алгоритм (`HS256`) + тип (`JWT`)              |
| `Payload`          | Claims: sub, name, roles, iat, exp            |
| `Signature`        | HMACSHA256(header + "." + payload, secret)    |

### 3.2. JWT Claims

| Claim              | Тип         | Описание                                      |
|--------------------|-------------|-----------------------------------------------|
| `sub`              | `String`    | Subject (user ID)                             |
| `name`             | `String`    | Имя пользователя                              |
| `roles`            | `String[]`  | Роли пользователя                             |
| `iat`              | `Long`      | Issued at (timestamp)                         |
| `exp`              | `Long`      | Expiration (timestamp)                        |
| `jti`              | `String`    | JWT ID (уникальный идентификатор)             |

### 3.3. JWT Flow

```
1. Login: POST /api/v1/auth/login {username, password}
   ↓
2. Server validates credentials, generates JWT
   ↓
3. Response: {accessToken, refreshToken, expiresIn}
   ↓
4. Client: Authorization: Bearer <accessToken>
   ↓
5. Server: JWTFilter validates token, sets SecurityContext
   ↓
6. Request processed with user roles
```

---

### Теория (roadmap)

- [ ] JWT structure, signing, validation (практика)

## 4. Authentication API

### 4.1. Login

```
POST /api/v1/auth/login
```

**Тело запроса:**

| Поле       | Тип      | Обязательно | Описание                          |
|------------|----------|-------------|-----------------------------------|
| `username` | `String` | Да          | Логин пользователя                |
| `password` | `String` | Да          | Пароль                            |

**Ответ — `200 OK`:**

```json
{
  "accessToken": "eyJhbGciOiJIUzI1NiIs...",
  "refreshToken": "eyJhbGciOiJIUzI1NiIs...",
  "tokenType": "Bearer",
  "expiresIn": 3600,
  "user": {
    "id": "user-001",
    "username": "john.doe",
    "roles": ["USER", "ADMIN"]
  }
}
```

**Ошибки:**

| Код | Условие                        |
|-----|--------------------------------|
| 401 | Invalid credentials            |
| 400 | Missing username or password   |

### 4.2. Refresh Token

```
POST /api/v1/auth/refresh
```

**Тело запроса:**

```json
{
  "refreshToken": "eyJhbGciOiJIUzI1NiIs..."
}
```

**Ответ — `200 OK`:**

```json
{
  "accessToken": "eyJhbGciOiJIUzI1NiIs...",
  "expiresIn": 3600
}
```

**Ошибки:**

| Код | Условие                        |
|-----|--------------------------------|
| 401 | Invalid or expired refresh token |
| 400 | Missing refresh token          |

### 4.3. Logout

```
POST /api/v1/auth/logout
```

**Headers:**

| Header           | Значение              |
|------------------|-----------------------|
| `Authorization`  | `Bearer <accessToken>`|

**Ответ — `200 OK`:**

```json
{
  "message": "Logged out successfully"
}
```

---

### Теория (roadmap)

- [ ] SecurityFilterChain и filter chain
- [ ] CORS, CSRF protection

## 5. Spring Security Configuration

### 5.1. SecurityFilterChain

**Таз на SecurityConfig:**

**Класс:** `SecurityConfig`
**Пакет:** `com.auto_payments.config`
**Аннотации:** `@Configuration`, `@EnableWebSecurity`
**Метод:** `filterChain(HttpSecurity http)` → `SecurityFilterChain`
**Принимает:** `HttpSecurity`
**Возвращает:** `SecurityFilterChain`
**Логика:** Настроить security:
- Отключить CSRF
- Включить CORS с `corsConfigurationSource()`
- `SessionCreationPolicy.STATELESS`
- Правила авторизации:
  - `/api/v1/auth/**` → `permitAll()`
  - `/actuator/**` → `permitAll()`
  - `/api/v1/admin/**` → `hasRole("ADMIN")`
  - Остальные → `authenticated()`
- Добавить JWT filter перед `UsernamePasswordAuthenticationFilter`

> **Задание:** Создать `SecurityConfig` с `SecurityFilterChain` bean.

---

### 5.2. JWT Filter

**Таз на `JwtFilter`:**

**Класс:** `JwtFilter`
**Пакет:** `com.auto_payments.security`
**Наследует:** `OncePerRequestFilter`
**Зависимости:** `JwtTokenProvider`

**Метод:** `doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)` → `void`
**Логика:**
1. Извлечь `Authorization` header
2. Проверить формат `Bearer <token>`
3. Валидировать JWT через `JwtTokenProvider`
4. Извлечь claims (sub, roles)
5. Создать `UsernamePasswordAuthenticationToken`
6. Set в `SecurityContextHolder`
7. Продолжить filter chain

> **Задание:** Создать `OncePerRequestFilter` для JWT валидации.

---

### Теория (roadmap)

- [ ] UserDetailsService, UserDetails

## 6. UserDetailsService

### 6.1. UserDetails

**Таз на `AppUserDetails`:**

**Класс:** `AppUserDetails`
**Пакет:** `com.auto_payments.security`
**Реализует:** `UserDetails`

**Поля:**

| Поле | Тип | Nullable | Описание |
|------|-----|----------|----------|
| `id` | `String` | Нет | ID пользователя |
| `username` | `String` | Нет | Логин |
| `password` | `String` | Нет | Хеш пароля |
| `roles` | `List<SimpleGrantedAuthority>` | Нет | Роли |

**Методы UserDetails:**

| Метод | Возвращает | Описание |
|-------|-----------|----------|
| `getAuthorities()` | `Collection<? extends GrantedAuthority>` | Роли пользователя |
| `getPassword()` | `String` | Хеш пароля |
| `getUsername()` | `String` | Логин |
| `isAccountNonExpired()` | `boolean` | Всегда true |
| `isAccountNonLocked()` | `boolean` | Всегда true |
| `isCredentialsNonExpired()` | `boolean` | Всегда true |
| `isEnabled()` | `boolean` | Всегда true |

> **Задание:** Создать `AppUserDetails` с полями id, username, password, roles. Реализовать `UserDetails`.

---

### 6.2. UserDetailsService

**Таз на `AppUserDetailsService`:**

**Класс:** `AppUserDetailsService`
**Пакет:** `com.auto_payments.service`
**Аннотация:** `@Service`
**Реализует:** `UserDetailsService`
**Зависимости:** `UserRepository`

**Метод:** `loadUserByUsername(String username)` → `UserDetails`
**Принимает:** `String username`
**Возвращает:** `UserDetails` (`AppUserDetails`)
**Логика:** Найти пользователя через `userRepository.findByUsername(username)`. Если не найден → бросить `UsernameNotFoundException`. Создать `AppUserDetails` из `AppUser` с префиксом `ROLE_` для ролей.

> **Задание:** Создать `UserDetailsService` с `loadUserByUsername`.

---

### 6.3. DTO JwtClaims

**Таз на `JwtClaims`:**

**Класс:** `JwtClaims`
**Пакет:** `com.auto_payments.dto`
**Поля:**

| Поле | Тип | Описание |
|------|-----|----------|
| `sub` | `String` | Subject (user ID) |
| `name` | `String` | Имя пользователя |
| `roles` | `String[]` | Роли |
| `iat` | `Long` | Issued at |
| `exp` | `Long` | Expiration |
| `jti` | `String` | JWT ID |

> **Задание:** Создать DTO для JWT claims.

---

### Теория (roadmap)

- [ ] PasswordEncoder (BCrypt, SCrypt, PBKDF2, Argon2)
- [ ] Hashing algorithms (bcrypt, scrypt, Argon2) (продолжение)
- [ ] Key management и rotation

## 7. PasswordEncoder

### 7.1. Алгоритмы

| Algorithm    | Безопасность | Скорость | Рекомендация                |
|--------------|--------------|----------|-----------------------------|
| BCrypt       | Высокая      | Медленная | **Рекомендуемый** (default) |
| Argon2       | Очень высокая| Очень медл.| Максимальная безопасность   |
| SCrypt       | Высокая      | Медленная | Альтернатива BCrypt         |
| PBKDF2       | Средняя      | Средняя   | Устаревший                  |

### 7.2. Настройка PasswordEncoder

**Таз на PasswordEncoderConfig:**

**Класс:** `PasswordEncoderConfig`
**Пакет:** `com.auto_payments.security`
**Аннотации:** `@Configuration`

**Метод:** `passwordEncoder()` → `PasswordEncoder`
**Возвращает:** `BCryptPasswordEncoder` со strength=12
**Логика:** Создать bean `BCryptPasswordEncoder` с максимальной strength (12 = 4096 итераций).

> **Задание:** Создать `@Bean PasswordEncoder` с BCrypt strength=12.

---

### 7.3. JwtTokenProvider

**Таз на `JwtTokenProvider`:**

**Класс:** `JwtTokenProvider`
**Пакет:** `com.auto_payments.security`
**Аннотация:** `@Component`

**Метод:** `generateAccessToken(AppUser user)` → `String`
**Принимает:** `AppUser user`
**Возвращает:** `String` JWT token
**Логика:** Создать JWT с claims: sub=user.id, name=user.username, roles=user.roles, iat=now, exp=now+3600, jti=UUID.

**Метод:** `generateRefreshToken(AppUser user)` → `String`
**Принимает:** `AppUser user`
**Возвращает:** `String` refresh token
**Логика:** Создать JWT с exp=now+86400.

**Метод:** `validateToken(String token)` → `boolean`
**Принимает:** `String token`
**Возвращает:** `boolean`
**Логика:** Проверить signature и expiration.

**Метод:** `getClaims(String token)` → `JwtClaims`
**Принимает:** `String token`
**Возвращает:** `JwtClaims`
**Логика:** Извлечь claims из валидного токена.

**Метод:** `getUsernameFromToken(String token)` → `String`
**Принимает:** `String token`
**Возвращает:** `String` username

> **Задание:** Создать `JwtTokenProvider` с методами генерации, валидации и парсинга токенов.

---

### Теория (roadmap)

- [ ] Role-based and attribute-based access control (RBAC/ABAC)
- [ ] Method security: @PreAuthorize, @PostAuthorize, @Secured

## 8. RBAC (Role-Based Access Control)

### 8.1. Роли

| Role       | Права                                                       |
|------------|-------------------------------------------------------------|
| `USER`     | CRUD своих автоплатежей, просмотр своих операций            |
| `ADMIN`    | Все права USER + управление всеми автоплатежами, админ API  |

### 8.2. @PreAuthorize

| Аннотация                              | Описание                                      |
|-----------------------------------------|-----------------------------------------------|
| `@PreAuthorize("hasRole('ADMIN')")`     | Только ADMIN                                  |
| `@PreAuthorize("hasAnyRole('USER','ADMIN')")` | USER или ADMIN                       |
| `@PreAuthorize("#id == authentication.name")` | Только владелец ресурса                |
| `@PreAuthorize("hasAuthority('PAYMENT_EXECUTE')")` | Специфическая authority               |

### 8.3. @PreAuthorize на методах контроллера

**Таз на авторизацию в контроллере:**

**Класс:** `AutoPaymentController`
**Mapping:** `@RequestMapping("/api/v1/auto-payments")`
**Аннотация класса:** `@PreAuthorize("isAuthenticated()")`

**Методы и их права доступа:**

| HTTP метод | Path | Аннотация | Описание |
|------------|------|-----------|----------|
| `POST` | `/api/v1/auto-payments` | `@PreAuthorize("hasAnyRole('USER', 'ADMIN')")` | Создание автоплатежа |
| `GET` | `/api/v1/auto-payments/{id}` | `@PreAuthorize("#id == authentication.name || hasRole('ADMIN')")` | Получение по ID (только владелец или ADMIN) |
| `GET` | `/api/v1/auto-payments` | `@PreAuthorize("hasAnyRole('USER', 'ADMIN')")` | Список автоплатежей |
| `PUT` | `/api/v1/auto-payments/{id}` | `@PreAuthorize("#id == authentication.name || hasRole('ADMIN')")` | Обновление |
| `DELETE` | `/api/v1/auto-payments/{id}` | `@PreAuthorize("hasRole('ADMIN')")` | Удаление (только ADMIN) |
| `PATCH` | `/api/v1/auto-payments/{id}/status` | `@PreAuthorize("hasAnyRole('USER', 'ADMIN')")` | Изменение статуса |

> **Задание:** Добавить `@PreAuthorize` аннотации на методы контроллера согласно таблице.

---

### 8.4. SecurityUtils

**Таз на `SecurityUtils`:**

**Класс:** `SecurityUtils`
**Пакет:** `com.auto_payments.security`

**Метод:** `getCurrentUserId()` → `Optional<String>`
**Возвращает:** `Optional<String>` ID текущего пользователя
**Логика:** Извлечь `Authentication` из `SecurityContextHolder`, вернуть `name`.

**Метод:** `getCurrentUserRoles()` → `Set<String>`
**Возвращает:** `Set<String>` ролей текущего пользователя
**Логика:** Извлечь `Authentication`, маппинг `GrantedAuthority.getAuthority()`.

> **Задание:** Создать утилиту для получения текущего пользователя из SecurityContext.

---

### Теория (roadmap)

- [ ] Security headers и best practices

## 9. Security Headers

### 9.1. Security Headers

**Таз на настройку security headers:**

**Метод:** `filterChain(HttpSecurity http)` → `SecurityFilterChain`
**Логика:** В конфигурации `SecurityFilterChain` добавить:

| Header | Значение | Метод настройки |
|--------|----------|----------------|
| `X-Content-Type-Options` | `nosniff` | `.headers(headers -> headers.contentTypeOptions(Customizer.withDefaults()))` |
| `X-Frame-Options` | `DENY` | `.headers(headers -> headers.frameOptions(frame -> frame.deny()))` |
| `X-XSS-Protection` | `1; mode=block` | `.headers(headers -> headers.xssProtection(xss -> xss.protect()))` |
| `Cache-Control` | `no-store` | `.headers(headers -> headers.cacheControl(cache -> cache.disable()))` |
| `Strict-Transport-Security` | `max-age=31536000` | Добавить через filter |
| `Content-Security-Policy` | `default-src 'self'` | Добавить через filter |
| `Referrer-Policy` | `same-origin` | `.headers(headers -> headers.referrerPolicy(ReferrerPolicyPolicy.SAME_ORIGIN))` |

> **Задание:** Настроить security headers в `SecurityFilterChain`.

---

### 9.2. CorsConfiguration

**Таз на `CorsConfig`:**

**Класс:** `CorsConfig`
**Пакет:** `com.auto_payments.config`

**Метод:** `corsConfigurationSource()` → `CorsConfigurationSource`
**Возвращает:** `UrlBasedCorsConfigurationSource`
**Логика:** Настроить CORS:
- `allowedOrigins`: `List.of("http://localhost:3000")`
- `allowedMethods`: `List.of("GET", "POST", "PUT", "PATCH", "DELETE")`
- `allowedHeaders`: `List.of("*")`
- `allowCredentials`: `true`
- `maxAge`: `3600L`
- `registerCorsConfiguration("/api/**", config)`

> **Задание:** Создать `CorsConfigurationSource` bean.

### 9.2. Security Headers

| Header                   | Значение                      | Описание                              |
|--------------------------|-------------------------------|---------------------------------------|
| `X-Content-Type-Options` | `nosniff`                     | Предотвращает MIME sniffing           |
| `X-Frame-Options`        | `DENY`                        | Запрещает iframe embedding            |
| `X-XSS-Protection`       | `1; mode=block`               | XSS filter                            |
| `Cache-Control`          | `no-store`                    | Не кэшировать чувствительные данные   |
| `Strict-Transport-Security` | `max-age=31536000`        | HSTS (только HTTPS)                   |
| `Content-Security-Policy`| `default-src 'self'`          | CSP                                   |
| `Referrer-Policy`        | `same-origin`                 | Referrer policy                       |

---

### Теория (roadmap)

- [ ] CORS, CSRF protection (продолжение)

## 10. CORS + CSRF

### 10.1. CORS Configuration

```java
@Bean
public CorsConfigurationSource corsConfigurationSource() {
    CorsConfiguration config = new CorsConfiguration();
    config.setAllowedOrigins(List.of("http://localhost:3000"));
    config.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE"));
    config.setAllowedHeaders(List.of("*"));
    config.setAllowCredentials(true);
    config.setMaxAge(3600L);

    UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
    source.registerCorsConfiguration("/api/**", config);
    return source;
}
```

### 10.2. CSRF

| Endpoint            | CSRF protection | Обоснование                     |
|---------------------|-----------------|---------------------------------|
| `GET`               | Disabled        | Safe method                     |
| `POST /auth/login`  | Disabled        | Stateless API                   |
| `POST /auto-payments`| Disabled       | JWT-based auth (stateless)      |
| `PUT/PATCH/DELETE`  | Disabled        | JWT-based auth (stateless)      |

> CSRF disabled для stateless JWT API. Включить для session-based auth.

---

### Теория (roadmap)

- [ ] OAuth 2.0 flows (Authorization Code, Client Credentials, PKCE) (продолжение)
- [ ] OAuth2 / OIDC — roles, scopes, clients

## 11. OAuth 2.0

### 11.1. Flows

| Flow                     | Когда использовать                    |
|--------------------------|---------------------------------------|
| Authorization Code + PKCE| SPA, Mobile apps                      |
| Client Credentials       | Service-to-service auth               |
| Authorization Code       | Web apps with server-side rendering   |

### 11.2. Client Configuration

```yaml
spring:
  security:
    oauth2:
      resourceserver:
        jwt:
          issuer-uri: https://auth.example.com
          jwk-set-uri: https://auth.example.com/.well-known/jwks.json
      client:
        registration:
          google:
            client-id: ${GOOGLE_CLIENT_ID}
            client-secret: ${GOOGLE_CLIENT_SECRET}
            scope: openid,profile,email
```

---

### Теория (roadmap)

- [ ] Audit logging

## 12. Audit Logging

### 12.1. Audit events

| Событие                    | Уровень    | Описание                              |
|----------------------------|------------|---------------------------------------|
| `LOGIN_SUCCESS`            | INFO       | Успешный вход                         |
| `LOGIN_FAILED`             | WARN       | Неудачная попытка входа               |
| `TOKEN_EXPIRED`            | WARN       | Истёкший токен                        |
| `UNAUTHORIZED_ACCESS`      | ERROR      | Попытка доступа без прав              |
| `PASSWORD_CHANGE`          | INFO       | Смена пароля                          |
| `ROLE_CHANGE`              | WARN       | Изменение ролей                       |

---

## 13. Ограничения

| Ограничение            | Значение                                    |
|------------------------|---------------------------------------------|
| Token expiration       | 3600 секунд (1 час)                         |
| Refresh token expiration| 86400 секунд (24 часа)                     |
| Password strength      | Min 8 chars, uppercase, lowercase, digit    |
| BCrypt strength        | 12                                            |
| Max login attempts     | 5 (account lock 15 min)                     |

---

## 14. HTTP-статусы (сводка)

| Код   | Значение                        |
|-------|---------------------------------|
| 200   | OK                              |
| 201   | Created                         |
| 204   | No Content                      |
| 400   | Bad Request                     |
| 401   | Unauthorized                    |
| 403   | Forbidden                       |
| 404   | Not Found                       |
| 409   | Conflict                        |
| 422   | Unprocessable Entity            |
| 500   | Internal Server Error           |
