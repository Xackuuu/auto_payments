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

```java
@Configuration
@EnableWebSecurity
public class SecurityConfig {
    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            .csrf(AbstractHttpConfigurer::disable)
            .cors(cors -> cors.configurationSource(corsConfigurationSource()))
            .sessionManagement(session -> session
                .sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/api/v1/auth/**").permitAll()
                .requestMatchers("/actuator/**").permitAll()
                .requestMatchers("/api/v1/admin/**").hasRole("ADMIN")
                .anyRequest().authenticated())
            .addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }
}
```

### 5.2. JWT Filter

| Шаг | Действие                                      |
|-----|-----------------------------------------------|
| 1   | Извлечь `Authorization` header                |
| 2   | Проверить формат `Bearer <token>`             |
| 3   | Валидировать JWT (signature, expiration)      |
| 4   | Извлечь claims (sub, roles)                   |
| 5   | Создать `UsernamePasswordAuthenticationToken` |
| 6   | Set в `SecurityContextHolder`                 |

---

### Теория (roadmap)

- [ ] UserDetailsService, UserDetails

## 6. UserDetailsService

### 6.1. UserDetails

```java
public class AppUserDetails implements UserDetails {
    private final String id;
    private final String username;
    private final String password;
    private final List<SimpleGrantedAuthority> roles;

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return roles;
    }

    @Override
    public String getPassword() { return password; }

    @Override
    public String getUsername() { return username; }

    @Override
    public boolean isAccountNonExpired() { return true; }

    @Override
    public boolean isAccountNonLocked() { return true; }

    @Override
    public boolean isCredentialsNonExpired() { return true; }

    @Override
    public boolean isEnabled() { return true; }
}
```

### 6.2. UserDetailsService

```java
@Service
public class AppUserDetailsService implements UserDetailsService {
    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        User user = userRepository.findByUsername(username)
            .orElseThrow(() -> new UsernameNotFoundException("User not found: " + username));

        return new AppUserDetails(
            user.getId(),
            user.getUsername(),
            user.getPassword(),
            user.getRoles().stream()
                .map(role -> new SimpleGrantedAuthority("ROLE_" + role.name()))
                .toList()
        );
    }
}
```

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

### 7.2. Настройка

```java
@Bean
public PasswordEncoder passwordEncoder() {
    return new BCryptPasswordEncoder(12); // strength = 12 (max)
}
```

| Parameter    | Значение | Описание                              |
|--------------|----------|---------------------------------------|
| `strength`   | 12       | Log rounds (2^12 = 4096 итераций)     |
| `secureRandom` | —      | SecureRandom instance                 |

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

### 8.3. Примеры

```java
@RestController
@RequestMapping("/api/v1/auto-payments")
public class AutoPaymentController {

    @PostMapping
    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    public ResponseEntity<AutoPaymentResponse> create(...) { ... }

    @GetMapping("/{id}")
    @PreAuthorize("#id == authentication.name || hasRole('ADMIN')")
    public ResponseEntity<AutoPaymentResponse> findById(@PathVariable String id) { ... }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> delete(@PathVariable String id) { ... }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    public ResponseEntity<StatusResponse> updateStatus(...) { ... }
}
```

---

### Теория (roadmap)

- [ ] Security headers и best practices

## 9. Security Headers

### 9.1. Настройка

```java
@Bean
public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
    http.headers(headers -> headers
        .contentTypeOptions(Customizer.withDefaults())      // X-Content-Type-Options: nosniff
        .frameOptions(frame -> frame.deny())                 // X-Frame-Options: DENY
        .xssProtection(xss -> xss.protect())                 // X-XSS-Protection: 1; mode=block
        .cacheControl(cache -> cache.disable())              // Cache-Control: no-store
        .referrerPolicy(ref -> ref.policy(ReferrerPolicyPolicy.SAME_ORIGIN))
    );
    return http.build();
}
```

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
