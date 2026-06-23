# Spec: F01. User Authentication

## 1. Technical Overview

**What:** Implement user authentication for AWS Flash Cards — registration, login, logout, current-session lookup, and a token-based password reset — backed by a session cookie issued by Spring Security and stored server-side via Spring Session JDBC. Because F01 is the single Foundation feature in the PRD, this work also scaffolds the project's persistence layer (Flyway, JPA), HTTP security baseline, REST conventions, and the Angular front-end shell that every later feature will extend.

**Why:** Every other feature requires an authenticated user identity, a configured persistence layer, a session/cookie middleware, a base routing scheme, and a shared error-response shape. Building those pieces inside F01 — rather than scattering them across later features — keeps the dependency graph honest and prevents scaffolding rework as the codebase grows.

**Scope:**

**Included:**
- Monorepo bootstrap: `/backend` (Maven + Spring Boot 3 + Java 21) and `/frontend` (Angular 17 CLI workspace)
- Persistence baseline: H2 for dev, PostgreSQL 16 for prod, Flyway migrations, Hibernate as JPA provider
- Spring Security configuration: cookie-based session auth, CSRF via `CookieCsrfTokenRepository`, BCrypt strength 12
- Spring Session JDBC tables and configuration for server-side session storage
- REST endpoints under `/api/v1/auth/*` for register, login, logout, current user, forgot password, reset password
- Account lockout policy (5 failed attempts within a 15-minute rolling window → 15-minute lockout)
- Password reset token issuance, hashing (SHA-256), expiry (30 minutes), and single-use enforcement
- Email delivery via `JavaMailSender` (AWS SES SMTP relay in prod, GreenMail in dev)
- Angular feature for `/register`, `/login`, `/forgot-password`, `/reset-password?token=…` with Reactive Forms
- Signals-based `AuthService`, `withCredentials` `HttpInterceptor`, functional `canActivate` guard
- Global API exception handler returning `ApiError` JSON

**Excluded (deferred to later features or out of v1):**
- OAuth / social login (out of scope per PRD Section 7)
- Multi-factor authentication (out of scope)
- Email change after registration (out of scope)
- Avatar uploads (out of scope)
- User-facing display-name change (PRD does not specify; deferred to F08 if ever needed)
- Real email transport tested against AWS SES live infrastructure (config + smoke test only in v1)

## 2. Architecture Impact

**Affected components:**

Backend (`/backend`):
- `src/main/java/com/awsflashcards/AwsFlashCardsApplication.java`
- `src/main/java/com/awsflashcards/config/SecurityConfig.java`
- `src/main/java/com/awsflashcards/config/SessionConfig.java`
- `src/main/java/com/awsflashcards/config/WebConfig.java`
- `src/main/java/com/awsflashcards/config/MailConfig.java`
- `src/main/java/com/awsflashcards/auth/User.java`
- `src/main/java/com/awsflashcards/auth/UserRepository.java`
- `src/main/java/com/awsflashcards/auth/PasswordResetToken.java`
- `src/main/java/com/awsflashcards/auth/PasswordResetTokenRepository.java`
- `src/main/java/com/awsflashcards/auth/AuthService.java`
- `src/main/java/com/awsflashcards/auth/AuthController.java`
- `src/main/java/com/awsflashcards/auth/LockoutPolicy.java`
- `src/main/java/com/awsflashcards/auth/EmailService.java`
- `src/main/java/com/awsflashcards/auth/dto/*.java`
- `src/main/java/com/awsflashcards/common/ApiError.java`
- `src/main/java/com/awsflashcards/common/GlobalExceptionHandler.java`
- `src/main/resources/application.yml` (+ `-dev.yml`, `-prod.yml`)
- `src/main/resources/db/migration/V1__create_users.sql`
- `src/main/resources/db/migration/V2__create_password_reset_tokens.sql`
- `src/main/resources/db/migration/V3__spring_session_jdbc.sql`

Frontend (`/frontend`):
- `src/app/app.config.ts`
- `src/app/app.routes.ts`
- `src/app/app.component.ts`
- `src/app/core/auth/auth.service.ts`
- `src/app/core/auth/auth.interceptor.ts`
- `src/app/core/auth/auth.guard.ts`
- `src/app/core/auth/models/user.model.ts`
- `src/app/features/auth/login/login.component.ts`
- `src/app/features/auth/register/register.component.ts`
- `src/app/features/auth/forgot-password/forgot-password.component.ts`
- `src/app/features/auth/reset-password/reset-password.component.ts`
- `proxy.conf.json`

**Data flow:**

```mermaid
graph TD
    A[User Browser] --> B["Angular 17 SPA"]
    B --> C["AuthService (signals)"]
    C --> D["HttpInterceptor (withCredentials)"]
    D --> E["/api/v1/auth/* REST endpoints"]
    E --> F["Spring Security Filter Chain (CSRF + Session)"]
    F --> G["AuthController"]
    G --> H["AuthService (backend)"]
    H --> I["UserRepository / PasswordResetTokenRepository"]
    I --> J["Database (H2 dev / Postgres prod)"]
    F --> K["Spring Session JDBC store"]
    K --> J
    H --> L["EmailService"]
    L --> M["JavaMailSender"]
    M --> N["AWS SES (prod) / GreenMail (dev)"]
```

## 3. Technical Decisions

| Decision | Chosen Approach | Alternative Considered | Trade-off |
|---|---|---|---|
| Session strategy | Opaque session id in HTTP-only cookie, server-side store via Spring Session JDBC | Stateless JWT in HTTP-only cookie | Accept a DB read per request (mitigated by Spring Session's session cache) in exchange for instant server-side revocation on logout and simpler lockout/security audits |
| Password hashing | BCrypt strength 12 via `BCryptPasswordEncoder` | Argon2id via `Argon2PasswordEncoder` | Accept slightly weaker memory-hard properties in exchange for zero native lib dependencies and battle-tested Spring Security defaults |
| Lockout state | `failed_attempt_count`, `last_failed_at`, `locked_until` columns on `users` | In-memory `ConcurrentHashMap` or Bucket4j | Accept one extra UPDATE per failed login in exchange for durability across restarts and trivial horizontal scaling |
| Password reset token | 32-byte URL-safe base64 random token, SHA-256 hash persisted in `password_reset_tokens` table with `expires_at` and `used_at` | Signed JWT with embedded expiry | Accept a DB read per reset attempt in exchange for instant revocation, single-use enforcement, and DB-leak resistance |
| CSRF | `CookieCsrfTokenRepository.withHttpOnlyFalse()` issuing `XSRF-TOKEN` cookie; Angular `HttpClient` auto-echoes it as `X-XSRF-TOKEN` | Disable CSRF and rely on `SameSite=Strict` only | Accept one extra header round-trip in exchange for defense-in-depth against subdomain takeover and stale-tab scenarios |
| DB strategy | H2 in-memory for dev + PostgreSQL 16 for prod | Postgres in dev and prod via Docker Compose | Accept the risk of dev/prod schema drift (mitigated by running Testcontainers integration tests on Postgres) in exchange for instant local startup |

## 4. Component Overview

**Backend:**

| File Path | New/Modified | Purpose | Key Responsibilities |
|---|---|---|---|
| `backend/pom.xml` | New | Maven build descriptor | Spring Boot 3 parent, dependencies (Web, Security, Data JPA, Validation, Session JDBC, Flyway, Mail, H2, Postgres, Testcontainers) |
| `backend/src/main/java/com/awsflashcards/AwsFlashCardsApplication.java` | New | Spring Boot entry point | `@SpringBootApplication` with `main` |
| `backend/src/main/java/com/awsflashcards/config/SecurityConfig.java` | New | `SecurityFilterChain` bean | Permits `/api/v1/auth/register`, `/login`, `/password/**`; requires auth elsewhere; configures CSRF cookie repository, BCrypt encoder, session cookie attributes |
| `backend/src/main/java/com/awsflashcards/config/SessionConfig.java` | New | Spring Session JDBC wiring | `@EnableJdbcHttpSession` with 30-day max inactive interval |
| `backend/src/main/java/com/awsflashcards/config/WebConfig.java` | New | Web MVC config | Base path `/api/v1`, content negotiation, default request charset |
| `backend/src/main/java/com/awsflashcards/config/MailConfig.java` | New | `JavaMailSender` bean | Profile-specific (`dev` → GreenMail SMTP at localhost; `prod` → AWS SES SMTP relay credentials from env) |
| `backend/src/main/java/com/awsflashcards/auth/User.java` | New | JPA entity for users | Email, displayName, passwordHash, lockout fields, timestamps; `@Table(name="users")` |
| `backend/src/main/java/com/awsflashcards/auth/UserRepository.java` | New | Spring Data repository | `findByEmailIgnoreCase`, `findByDisplayNameIgnoreCase`, `existsByEmailIgnoreCase`, `existsByDisplayNameIgnoreCase` |
| `backend/src/main/java/com/awsflashcards/auth/PasswordResetToken.java` | New | JPA entity | userId, tokenHash, expiresAt, usedAt, createdAt |
| `backend/src/main/java/com/awsflashcards/auth/PasswordResetTokenRepository.java` | New | Spring Data repository | `findByTokenHash`, `deleteByExpiresAtBefore` |
| `backend/src/main/java/com/awsflashcards/auth/LockoutPolicy.java` | New | Business rule for lockout | Read/increment failed counters, decide `locked_until`, reset on success |
| `backend/src/main/java/com/awsflashcards/auth/AuthService.java` | New | Domain service | `register`, `login`, `logout`, `currentUser`, `forgotPassword`, `resetPassword` |
| `backend/src/main/java/com/awsflashcards/auth/EmailService.java` | New | Email abstraction | `sendPasswordResetEmail(toEmail, displayName, resetUrl)` |
| `backend/src/main/java/com/awsflashcards/auth/AuthController.java` | New | REST controller `/api/v1/auth/**` | Six endpoints, DTO binding + Bean Validation |
| `backend/src/main/java/com/awsflashcards/auth/dto/RegisterRequest.java` | New | DTO | email, password, displayName |
| `backend/src/main/java/com/awsflashcards/auth/dto/LoginRequest.java` | New | DTO | email, password |
| `backend/src/main/java/com/awsflashcards/auth/dto/ForgotPasswordRequest.java` | New | DTO | email |
| `backend/src/main/java/com/awsflashcards/auth/dto/ResetPasswordRequest.java` | New | DTO | token, newPassword |
| `backend/src/main/java/com/awsflashcards/auth/dto/UserResponse.java` | New | DTO | id, email, displayName |
| `backend/src/main/java/com/awsflashcards/common/ApiError.java` | New | Error envelope | `code`, `message`, `fieldErrors` |
| `backend/src/main/java/com/awsflashcards/common/GlobalExceptionHandler.java` | New | `@RestControllerAdvice` | Maps validation, auth, and domain exceptions to `ApiError` with correct HTTP status |
| `backend/src/main/resources/application.yml` | New | Base config | Spring profiles, JPA, Flyway, server port 8080 |
| `backend/src/main/resources/application-dev.yml` | New | Dev profile | H2 datasource, GreenMail config, debug logging |
| `backend/src/main/resources/application-prod.yml` | New | Prod profile | Postgres datasource via env vars, AWS SES SMTP, info logging |

**Frontend:**

| File Path | New/Modified | Purpose | Key Responsibilities |
|---|---|---|---|
| `frontend/angular.json` | New | Angular CLI workspace config | Builder, assets, styles |
| `frontend/package.json` | New | NPM dependencies | Angular 17 packages, Karma/Jasmine |
| `frontend/proxy.conf.json` | New | Dev server proxy | Forward `/api` → `http://localhost:8080` |
| `frontend/src/app/app.config.ts` | New | App-level providers | `provideHttpClient(withInterceptors([...]))`, `provideRouter`, `provideAnimations` |
| `frontend/src/app/app.routes.ts` | New | Route definitions | `/login`, `/register`, `/forgot-password`, `/reset-password`, catch-all redirect for guarded routes |
| `frontend/src/app/app.component.ts` | New | Shell component | Router outlet, header placeholder, reads auth state from `AuthService` |
| `frontend/src/app/core/auth/auth.service.ts` | New | Auth state and HTTP calls | Signals for `currentUser` and `isAuthenticated`; methods `register`, `login`, `logout`, `loadCurrentUser`, `forgotPassword`, `resetPassword` |
| `frontend/src/app/core/auth/auth.interceptor.ts` | New | HTTP interceptor | Adds `withCredentials: true`, passes XSRF cookie automatically via Angular's built-in support |
| `frontend/src/app/core/auth/auth.guard.ts` | New | Functional `canActivate` | Redirects unauthenticated users to `/login` with `returnUrl` query param |
| `frontend/src/app/core/auth/models/user.model.ts` | New | TS interface | `User { id; email; displayName }` |
| `frontend/src/app/features/auth/register/register.component.ts` | New | Registration page | Reactive Form, calls `AuthService.register`, shows field-level errors, redirects on success |
| `frontend/src/app/features/auth/login/login.component.ts` | New | Login page | Reactive Form, calls `AuthService.login`, shows generic auth error |
| `frontend/src/app/features/auth/forgot-password/forgot-password.component.ts` | New | Forgot-password page | Email input, calls `AuthService.forgotPassword`, shows success state |
| `frontend/src/app/features/auth/reset-password/reset-password.component.ts` | New | Reset-password page | Reads `token` from query string, new-password form, calls `AuthService.resetPassword` |

**Database:**

| Migration File | Tables Affected | Operation | Notes |
|---|---|---|---|
| `V1__create_users.sql` | `users` | CREATE | Primary entity for accounts; includes lockout columns and unique indexes for email + displayName |
| `V2__create_password_reset_tokens.sql` | `password_reset_tokens` | CREATE | Single-use, hashed reset tokens with expiry and FK to `users` |
| `V3__spring_session_jdbc.sql` | `SPRING_SESSION`, `SPRING_SESSION_ATTRIBUTES` | CREATE | Standard Spring Session JDBC schema (copied from `spring-session-jdbc` resources) |

## 5. API Contracts

All endpoints share these conventions:
- Base path: `/api/v1`
- Request/response content type: `application/json`
- Session cookie: HTTP-only, `SameSite=Lax`, `Secure` in prod, max-age 30 days (rolling)
- CSRF: any non-GET request must include the `X-XSRF-TOKEN` header matching the `XSRF-TOKEN` cookie

---

**Endpoint: Register**
- **Method:** POST
- **Path:** `/api/v1/auth/register`
- **Authentication:** Public

**Request:**

| Field | Type | Required | Validation | Description |
|---|---|---|---|---|
| `email` | `string` | Yes | Valid email format, max 254 chars | Account email |
| `password` | `string` | Yes | 8–72 chars, ≥1 letter, ≥1 number | Plaintext password (TLS-only) |
| `displayName` | `string` | Yes | 3–30 chars, `^[A-Za-z0-9_]+$`, unique | Public display name |

**Request Example:**
```json
{
  "email": "alice@example.com",
  "password": "Hunter2024",
  "displayName": "alice_aws"
}
```

**Response (Success — 201):**

| Field | Type | Description |
|---|---|---|
| `status` | `string` | Always "success" |
| `data.id` | `uuid` | New user id |
| `data.email` | `string` | Echoed email |
| `data.displayName` | `string` | Echoed display name |

**Response Example:**
```json
{
  "status": "success",
  "data": {
    "id": "8c0f1c52-7f1c-4f6a-b8b1-7a7e1b7c8f01",
    "email": "alice@example.com",
    "displayName": "alice_aws"
  }
}
```

Side effects: a session cookie is issued and the user is auto-logged-in.

**Error Codes:**

| Code | HTTP Status | Description |
|---|---|---|
| `AUTH001` | 409 | Email already registered |
| `AUTH002` | 409 | Display name already taken |
| `AUTH005` | 400 | Validation failure (`fieldErrors` populated) |

---

**Endpoint: Login**
- **Method:** POST
- **Path:** `/api/v1/auth/login`
- **Authentication:** Public

**Request:**

| Field | Type | Required | Validation | Description |
|---|---|---|---|---|
| `email` | `string` | Yes | Non-blank | Account email |
| `password` | `string` | Yes | Non-blank | Plaintext password |

**Request Example:**
```json
{ "email": "alice@example.com", "password": "Hunter2024" }
```

**Response (Success — 200):**

| Field | Type | Description |
|---|---|---|
| `status` | `string` | Always "success" |
| `data.id` | `uuid` | User id |
| `data.email` | `string` | User email |
| `data.displayName` | `string` | User display name |

**Response Example:**
```json
{
  "status": "success",
  "data": {
    "id": "8c0f1c52-7f1c-4f6a-b8b1-7a7e1b7c8f01",
    "email": "alice@example.com",
    "displayName": "alice_aws"
  }
}
```

Side effects: session cookie issued; lockout counters reset on success.

**Error Codes:**

| Code | HTTP Status | Description |
|---|---|---|
| `AUTH003` | 401 | Invalid credentials (generic — never reveals if email exists) |
| `AUTH004` | 423 | Account temporarily locked; response body includes `lockedUntil` ISO timestamp |
| `AUTH005` | 400 | Validation failure |

---

**Endpoint: Logout**
- **Method:** POST
- **Path:** `/api/v1/auth/logout`
- **Authentication:** Required (active session)

**Request:** Empty body.

**Response (Success — 204):** Empty body. The session cookie is expired in the response (`Max-Age=0`).

**Error Codes:**

| Code | HTTP Status | Description |
|---|---|---|
| `AUTH008` | 401 | No active session |
| `AUTH007` | 403 | CSRF token missing or invalid |

---

**Endpoint: Current Session**
- **Method:** GET
- **Path:** `/api/v1/auth/me`
- **Authentication:** Required

**Request:** Empty body.

**Response (Success — 200):**

| Field | Type | Description |
|---|---|---|
| `status` | `string` | Always "success" |
| `data.id` | `uuid` | User id |
| `data.email` | `string` | User email |
| `data.displayName` | `string` | User display name |

**Response Example:**
```json
{
  "status": "success",
  "data": {
    "id": "8c0f1c52-7f1c-4f6a-b8b1-7a7e1b7c8f01",
    "email": "alice@example.com",
    "displayName": "alice_aws"
  }
}
```

**Error Codes:**

| Code | HTTP Status | Description |
|---|---|---|
| `AUTH008` | 401 | No active session |

---

**Endpoint: Forgot Password**
- **Method:** POST
- **Path:** `/api/v1/auth/password/forgot`
- **Authentication:** Public

**Request:**

| Field | Type | Required | Validation | Description |
|---|---|---|---|---|
| `email` | `string` | Yes | Valid email format | Email associated with the account |

**Request Example:**
```json
{ "email": "alice@example.com" }
```

**Response (Success — 202):** Always returns the same response shape regardless of whether the email exists (do not reveal account existence).

```json
{ "status": "success", "data": { "message": "If an account exists, a reset email has been sent." } }
```

Side effects (when email matches an account): a 32-byte URL-safe base64 token is generated, SHA-256-hashed, stored in `password_reset_tokens` with `expires_at = now + 30 minutes`, and an email is sent with a link of the form `https://<host>/reset-password?token=<raw-token>`.

**Error Codes:**

| Code | HTTP Status | Description |
|---|---|---|
| `AUTH005` | 400 | Validation failure |

---

**Endpoint: Reset Password**
- **Method:** POST
- **Path:** `/api/v1/auth/password/reset`
- **Authentication:** Public

**Request:**

| Field | Type | Required | Validation | Description |
|---|---|---|---|---|
| `token` | `string` | Yes | Non-blank | Raw reset token from the email link |
| `newPassword` | `string` | Yes | 8–72 chars, ≥1 letter, ≥1 number | New password |

**Request Example:**
```json
{ "token": "X3kRfn8…", "newPassword": "BetterPass1" }
```

**Response (Success — 204):** Empty body. The user is NOT auto-logged-in; they must log in with the new password.

Side effects: the token row is marked `used_at = now()`; the user's `password_hash` is updated and lockout counters are cleared.

**Error Codes:**

| Code | HTTP Status | Description |
|---|---|---|
| `AUTH006` | 410 | Reset token invalid, expired, or already used |
| `AUTH005` | 400 | Validation failure (`newPassword` does not meet policy) |

---

**Shared error envelope (all endpoints):**

```json
{
  "status": "error",
  "error": {
    "code": "AUTH005",
    "message": "Validation failed",
    "fieldErrors": [
      { "field": "password", "message": "Password must contain at least one number" }
    ]
  }
}
```

## 6. Data Model

**Table: `users`**

| Column | Type | Nullable | Default | Description |
|---|---|---|---|---|
| `id` | `uuid` | No | random UUID | Primary key |
| `email` | `varchar(254)` | No | - | RFC-compliant max length; stored case-preserved, queried case-insensitively |
| `display_name` | `varchar(30)` | No | - | Public name; alphanumeric + underscore |
| `password_hash` | `varchar(60)` | No | - | BCrypt hash (always 60 chars) |
| `failed_attempt_count` | `int` | No | `0` | Rolling failed-login counter |
| `last_failed_at` | `timestamptz` | Yes | `NULL` | Timestamp of the most recent failure |
| `locked_until` | `timestamptz` | Yes | `NULL` | If set and `> now()`, account is locked |
| `created_at` | `timestamptz` | No | `now()` | Row creation |
| `updated_at` | `timestamptz` | No | `now()` | Row last update |

**Indexes:**

| Index Name | Columns | Type | Purpose |
|---|---|---|---|
| `pk_users` | `id` | btree (PK) | Primary key |
| `ux_users_email` | `LOWER(email)` | btree (unique) | Case-insensitive email uniqueness |
| `ux_users_display_name` | `LOWER(display_name)` | btree (unique) | Case-insensitive display-name uniqueness |
| `ix_users_locked_until` | `locked_until` | btree | Cleanup queries that expire locks |

**Constraints:**

| Constraint | Type | Definition | Purpose |
|---|---|---|---|
| `pk_users` | PRIMARY KEY | `id` | Unique identifier |
| `ck_users_failed_attempt_count` | CHECK | `failed_attempt_count >= 0` | Reject negative counters |
| `ck_users_display_name_format` | CHECK | `display_name ~ '^[A-Za-z0-9_]+$'` (Postgres); enforced in app for H2 | Reject invalid characters |

**Migration Example (`V1__create_users.sql`):**
```sql
CREATE TABLE users (
    id                    UUID PRIMARY KEY,
    email                 VARCHAR(254) NOT NULL,
    display_name          VARCHAR(30)  NOT NULL,
    password_hash         VARCHAR(60)  NOT NULL,
    failed_attempt_count  INTEGER      NOT NULL DEFAULT 0,
    last_failed_at        TIMESTAMP WITH TIME ZONE,
    locked_until          TIMESTAMP WITH TIME ZONE,
    created_at            TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at            TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT ck_users_failed_attempt_count CHECK (failed_attempt_count >= 0)
);

CREATE UNIQUE INDEX ux_users_email        ON users (LOWER(email));
CREATE UNIQUE INDEX ux_users_display_name ON users (LOWER(display_name));
CREATE INDEX        ix_users_locked_until ON users (locked_until);
```

---

**Table: `password_reset_tokens`**

| Column | Type | Nullable | Default | Description |
|---|---|---|---|---|
| `id` | `uuid` | No | random UUID | Primary key |
| `user_id` | `uuid` | No | - | FK to `users.id` |
| `token_hash` | `char(64)` | No | - | SHA-256 hex digest of the raw token |
| `expires_at` | `timestamptz` | No | - | `created_at + 30 minutes` |
| `used_at` | `timestamptz` | Yes | `NULL` | Set when the token is consumed |
| `created_at` | `timestamptz` | No | `now()` | Issuance timestamp |

**Indexes:**

| Index Name | Columns | Type | Purpose |
|---|---|---|---|
| `pk_password_reset_tokens` | `id` | btree (PK) | Primary key |
| `ux_prt_token_hash` | `token_hash` | btree (unique) | Fast lookup by token, prevents collisions |
| `ix_prt_user_id` | `user_id` | btree | Lookup active tokens for a user |
| `ix_prt_expires_at` | `expires_at` | btree | Scheduled purge of expired tokens |

**Constraints:**

| Constraint | Type | Definition | Purpose |
|---|---|---|---|
| `pk_password_reset_tokens` | PRIMARY KEY | `id` | Unique identifier |
| `fk_prt_user` | FOREIGN KEY | `user_id REFERENCES users(id) ON DELETE CASCADE` | Token tied to its user |

**Migration Example (`V2__create_password_reset_tokens.sql`):**
```sql
CREATE TABLE password_reset_tokens (
    id          UUID PRIMARY KEY,
    user_id     UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    token_hash  CHAR(64) NOT NULL,
    expires_at  TIMESTAMP WITH TIME ZONE NOT NULL,
    used_at     TIMESTAMP WITH TIME ZONE,
    created_at  TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE UNIQUE INDEX ux_prt_token_hash ON password_reset_tokens (token_hash);
CREATE INDEX        ix_prt_user_id    ON password_reset_tokens (user_id);
CREATE INDEX        ix_prt_expires_at ON password_reset_tokens (expires_at);
```

---

**Spring Session JDBC (`V3__spring_session_jdbc.sql`):**

The migration is copied verbatim from the `org/springframework/session/jdbc/schema-postgresql.sql` resource shipped by Spring Session JDBC (and the H2 variant for the dev profile via `spring.session.jdbc.initialize-schema=embedded`). It creates `SPRING_SESSION` and `SPRING_SESSION_ATTRIBUTES` with the indexes Spring Session expects. No project-specific changes.

**Cross-Database Notes:**
- UUID generation: H2 supports `RANDOM_UUID()`; Postgres requires `pgcrypto` (`gen_random_uuid()`). The application generates UUIDs in Java (`UUID.randomUUID()`) so the migrations don't depend on either function.
- Case-insensitive uniqueness: Postgres uses `LOWER(...)` functional indexes; H2 emulates this with the same syntax. JPA queries use `findByEmailIgnoreCase`.
- Time zones: all timestamp columns use `TIMESTAMP WITH TIME ZONE` and map to `java.time.Instant` in entities.

## 7. Testing Strategy

**Backend test file structure:**

| Test File | Test Type | Target | Coverage Goal |
|---|---|---|---|
| `backend/src/test/java/com/awsflashcards/auth/AuthServiceTest.java` | Unit | `AuthService` | 90% |
| `backend/src/test/java/com/awsflashcards/auth/LockoutPolicyTest.java` | Unit | `LockoutPolicy` | 95% |
| `backend/src/test/java/com/awsflashcards/auth/AuthControllerWebMvcTest.java` | Slice (MockMvc) | `AuthController` | 85% |
| `backend/src/test/java/com/awsflashcards/auth/AuthIntegrationTest.java` | Integration (Testcontainers Postgres) | End-to-end auth flows | 80% |
| `backend/src/test/java/com/awsflashcards/auth/PasswordResetIntegrationTest.java` | Integration (Testcontainers Postgres + GreenMail) | Forgot/reset flow | 80% |

**Frontend test file structure:**

| Test File | Test Type | Target | Coverage Goal |
|---|---|---|---|
| `frontend/src/app/core/auth/auth.service.spec.ts` | Unit (Jasmine/Karma) | `AuthService` | 90% |
| `frontend/src/app/core/auth/auth.guard.spec.ts` | Unit | `authGuard` | 95% |
| `frontend/src/app/features/auth/register/register.component.spec.ts` | Component | Register page | 80% |
| `frontend/src/app/features/auth/login/login.component.spec.ts` | Component | Login page | 80% |
| `frontend/src/app/features/auth/forgot-password/forgot-password.component.spec.ts` | Component | Forgot-password page | 75% |
| `frontend/src/app/features/auth/reset-password/reset-password.component.spec.ts` | Component | Reset-password page | 75% |

**`AuthServiceTest` (backend) — key functions:**

| Test Function | Description | Assertions |
|---|---|---|
| `register_success_returnsUserAndAutoLogsIn` | Happy path | New row in users; session created; password hash starts with `$2a$12$` |
| `register_duplicateEmail_throwsConflict` | PRD F01 acceptance | Throws `EmailAlreadyRegisteredException`; HTTP 409 in controller test |
| `register_duplicateDisplayName_throwsConflict` | Display name uniqueness | Throws `DisplayNameTakenException` |
| `register_invalidPassword_throwsValidation` | Password policy | Throws `ConstraintViolationException` with field errors |
| `login_validCredentials_resetsFailedCounters` | Acceptance criterion | `failed_attempt_count == 0` after success |
| `login_invalidCredentials_incrementsCounter` | Lockout tracking | `failed_attempt_count == 1`, `last_failed_at` set |
| `login_unknownEmail_genericError` | PRD: "Invalid credentials" — generic | Throws same exception as wrong password |
| `login_fiveFailures_locksAccount` | PRD F01 acceptance | `locked_until == last_failed_at + 15 min` |
| `login_duringLockout_rejects` | PRD F01 acceptance | Throws `AccountLockedException` even if password is correct |
| `login_afterLockoutExpires_succeeds` | Acceptance criterion | After advancing clock past `locked_until`, login succeeds |
| `forgotPassword_unknownEmail_returns202` | Email-existence privacy | No token row created; same response shape |
| `forgotPassword_existingEmail_persistsHashedToken` | Hashing | DB row has SHA-256 of raw token; raw token never persisted |
| `resetPassword_validToken_updatesHashAndMarksUsed` | Acceptance criterion | `password_hash` changed; `used_at != null` |
| `resetPassword_expiredToken_throws410` | Acceptance criterion | Throws `InvalidResetTokenException` |
| `resetPassword_reusedToken_throws410` | Single-use enforcement | Second call with same raw token throws |
| `logout_invalidatesSession` | Acceptance criterion | `SPRING_SESSION` row deleted; cookie cleared in response |

**`LockoutPolicyTest` (backend) — key functions:**

| Test Function | Description | Assertions |
|---|---|---|
| `recordFailure_withinWindow_increments` | Rolling 15-min window | Counter goes up; lock not yet set |
| `recordFailure_afterWindowExpires_resetsCounter` | Window expiry | Counter resets to 1 |
| `recordFailure_atFifthInWindow_setsLock` | Lockout trigger | `locked_until == now + 15 min` |
| `isLocked_beforeUntil_true` | Lockout check | Returns true |
| `isLocked_afterUntil_false` | Lockout expiry | Returns false |
| `recordSuccess_clearsCounters` | Reset | Counter, `last_failed_at`, `locked_until` all cleared |

**`AuthControllerWebMvcTest` (backend) — key functions:**

| Test Function | Description | Assertions |
|---|---|---|
| `register_returns201AndUserResponse` | Wire-format check | JSON path matches contract; `Set-Cookie: SESSION=...` present |
| `register_409OnDuplicateEmail` | Error envelope | Response body has `error.code == "AUTH001"` |
| `login_401WithGenericError` | Security | Body never includes "user not found" wording |
| `login_423WithLockedUntil` | Acceptance criterion | Body includes ISO `lockedUntil`; HTTP 423 |
| `logout_403WhenCsrfMissing` | CSRF | No `X-XSRF-TOKEN` header → 403 |
| `me_401WhenNoSession` | Auth guard | Empty session cookie → 401 |
| `passwordForgot_alwaysReturns202` | Privacy | Same shape regardless of email existence |
| `passwordReset_410OnExpiredToken` | Acceptance criterion | Body has `error.code == "AUTH006"` |

**`AuthIntegrationTest` (backend, Testcontainers Postgres) — key functions:**

| Test Function | Description | Assertions |
|---|---|---|
| `endToEnd_registerLoginMeLogout` | Golden path | Cookies flow correctly across requests; Postgres rows match expectations |
| `csrf_xsrfCookieAndHeaderRoundTrip` | CSRF flow | First GET returns XSRF-TOKEN; mutation includes X-XSRF-TOKEN; succeeds |
| `lockout_realPostgres_persistsAcrossRequests` | Persistence | After 5 failures, a fresh HTTP request still sees locked state |

**`PasswordResetIntegrationTest` (backend, Testcontainers Postgres + GreenMail) — key functions:**

| Test Function | Description | Assertions |
|---|---|---|
| `forgot_sendsEmailWithResetLink` | Email transport | GreenMail captures one message; link contains the raw token query param |
| `reset_completeFlowFromEmailLink` | End-to-end | Token from captured email → reset endpoint → new password works on login |

**`AuthService` (frontend) — key functions:**

| Test Function | Description | Assertions |
|---|---|---|
| `register_callsApiAndUpdatesSignals` | Signal mutation | `currentUser()` set; `isAuthenticated()` true |
| `login_genericErrorOn401` | UX | Same error message regardless of underlying cause |
| `logout_clearsSignalsAndCallsApi` | Logout | Signals reset; POST `/logout` issued |
| `loadCurrentUser_on401_returnsNull` | Boot path | Returns null without throwing; signals stay cleared |

**`authGuard` — key functions:**

| Test Function | Description | Assertions |
|---|---|---|
| `unauthenticated_redirectsToLoginWithReturnUrl` | Guard | Router navigates to `/login?returnUrl=...` |
| `authenticated_allowsAccess` | Guard | Returns true |

**Component tests (`register`, `login`, `forgot-password`, `reset-password`)** cover: Reactive Form validation (required, pattern, length), submission disables button while pending, displays generic auth error on 401, displays field errors from `fieldErrors`, redirects to `/` (or `returnUrl`) on success.

**PRD acceptance-criteria coverage map:**

| PRD F01 Acceptance Criterion | Covered by |
|---|---|
| Register with valid email + 8-char/letter/number password | `register_success_returnsUserAndAutoLogsIn`, `register_returns201AndUserResponse` |
| Duplicate email returns specific error | `register_duplicateEmail_throwsConflict`, `register_409OnDuplicateEmail` |
| Login persists 30-day HTTP-only cookie | `endToEnd_registerLoginMeLogout` (cookie attributes assertion) |
| Invalid credentials show generic message | `login_unknownEmail_genericError`, `login_401WithGenericError`, `AuthService.login_genericErrorOn401` |
| 5 failed attempts in 15 minutes lock the account | `login_fiveFailures_locksAccount`, `lockout_realPostgres_persistsAcrossRequests` |
| Lockout expires after 15 minutes | `login_afterLockoutExpires_succeeds`, `isLocked_afterUntil_false` |
| Reset token valid for 30 minutes (single-use) | `resetPassword_validToken_updatesHashAndMarksUsed`, `resetPassword_reusedToken_throws410` |
| Expired or reused reset tokens rejected | `resetPassword_expiredToken_throws410`, `passwordReset_410OnExpiredToken` |
| Logout invalidates session cookie | `logout_invalidatesSession` (asserts cookie cleared + SPRING_SESSION row deleted) |

**Cross-feature integration:** F01 has no `Consumes` block in the PRD. There are therefore no F01-side cross-feature integration tests at this point; subsequent features (F02 onward) will add their own integration tests against the auth scaffolding established here.
