# Salon SaaS Backend

Multi-tenant Salon SaaS backend — modular monolith. Java 21, Spring Boot 3.4.5, PostgreSQL 16.

## Running locally

```bash
docker compose up -d
./gradlew bootRun
```

Flyway migrations run on startup. RS256 JWT keys are auto-generated into `./keys/` on first boot.

## Running tests

Testcontainers Docker socket is broken on this machine (Docker Desktop desktop-linux context returns Status 400 from the Docker API). Use the external-DB fallback instead:

```bash
docker compose up -d
./gradlew test \
  -P"test.db.url=jdbc:postgresql://localhost:5432/salon_saas" \
  -P"test.db.username=salon_app" \
  -P"test.db.password=changeme"
```

ArchUnit tests (`ModuleBoundaryTest`) don't need Docker and can run standalone:

```bash
./gradlew test --tests "com.salonsaas.architecture.*"
```

## Tech stack

| Layer | Choice |
|---|---|
| Runtime | Java 21 |
| Framework | Spring Boot 3.4.5 |
| Build | Gradle Kotlin DSL (`build.gradle.kts`) |
| Database | PostgreSQL 16 (Docker for local) |
| Migrations | Flyway — migrations in `src/main/resources/db/migration/` |
| JWT | JJWT 0.12.6, RS256, keys in `./keys/` |
| Rate limiting | Bucket4j in-memory (no Redis) |
| Module verification | Spring Modulith core (no JPA starter — we use our own outbox) |
| Integration tests | Testcontainers (broken on this machine, use `-Ptest.db.url` fallback) |
| Module boundary tests | ArchUnit |

## Module boundary rules

Enforced by `ModuleBoundaryTest` — violations **fail the build**.

- **Public packages** (`api/`, `application/`, `events/`): other modules may import these
- **Internal packages** (`domain/`, `infrastructure/`): other modules must NOT import these
- Cross-module **sync** communication: only through interfaces in `application/`
- Cross-module **async** communication: only through events in `events/`
- No cross-module database joins; each module owns its schema
- `shared/` is freely importable by all modules

## Database schemas

| Schema | Tables |
|---|---|
| `tenant_schema` | `tenants` |
| `auth_schema` | `users`, `refresh_tokens` (RLS enabled on `users`) |
| `shared_schema` | `outbox` |

RLS on `auth_schema.users` uses session variable `app.tenant_id`, set by `TenantInterceptor` before each request.

## Auth

- Access token: RS256 JWT, 15-minute TTL
- Refresh token: SHA-256 hashed, stored in DB, delivered as `httpOnly` cookie
- Account lockout: 5 failed attempts → 15-minute lockout (`noRollbackFor` on login to persist the counter)
- Refresh rotation: each `/auth/refresh` invalidates the old token

## Key gotchas

- `OutboxEntry.payload` is a `String` mapped to a `jsonb` column — requires `@JdbcTypeCode(SqlTypes.JSON)` or Postgres rejects the insert
- `CHAR(3)` in SQL maps to `bpchar` in PostgreSQL; Hibernate expects `varchar` — use `VARCHAR(3)` in migrations
- `@Transactional` rolls back `recordFailedLogin()` saves when an exception is thrown — `login()` uses `noRollbackFor = {UnauthorizedException.class, BusinessException.class}`
- Rate limiter capacity (5/min) collides with account lockout threshold (5 attempts) — test profile overrides capacity to 100 via `src/test/resources/application-test.yml`
- Spring Security defaults to 403 for unauthenticated requests — custom `AuthenticationEntryPoint` in `SecurityConfig` returns 401
- Spring Modulith JPA starter requires an `event_publication` table we don't have — only `spring-modulith-starter-core` is included

## Modules (this session)

- `shared/` — tenant context, security filters, exception handling, outbox, rate limiting, config
- `auth/` — register, login, refresh, logout, /me
- `tenant/` — tenant CRUD, public subdomain lookup

## Out of scope (future sessions)

Employee, Catalog, Booking, Theme, Payment, Notification modules, email/SMS, Stripe, WebSockets, CI/CD.
