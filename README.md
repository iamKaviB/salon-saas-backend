# Salon SaaS Backend

Multi-tenant Salon SaaS backend — modular monolith built with Java 21, Spring Boot 3.4, and PostgreSQL 16.

## Quick Start

### Prerequisites
- Java 21
- Docker (for PostgreSQL)

### 1. Start the database
```bash
docker compose up -d
```

### 2. Run the application
```bash
./gradlew bootRun
```

Flyway migrations run automatically on startup. The app generates RS256 JWT keys in `./keys/` on first boot.

### 3. Verify
```bash
# Register a salon
curl -X POST http://localhost:8080/api/v1/auth/register \
  -H "Content-Type: application/json" \
  -d '{
    "email": "owner@mysalon.com",
    "password": "SecurePass1!",
    "firstName": "Jane",
    "lastName": "Doe",
    "businessName": "My Salon",
    "subdomain": "my-salon"
  }'

# Use the returned accessToken for authenticated requests
curl http://localhost:8080/api/v1/auth/me \
  -H "Authorization: Bearer <accessToken>"

# Public lookup (no auth)
curl http://localhost:8080/api/v1/public/tenants/by-subdomain/my-salon
```

Swagger UI (dev profile): http://localhost:8080/swagger-ui.html

## Running Tests
```bash
./gradlew test
```

Tests use Testcontainers — Docker must be running.

## Environment Variables

| Variable | Default | Description |
|---|---|---|
| `DB_HOST` | `localhost` | PostgreSQL host |
| `DB_PORT` | `5432` | PostgreSQL port |
| `DB_NAME` | `salon_saas` | Database name |
| `DB_USER` | `salon_app` | Database user |
| `DB_PASSWORD` | `changeme` | Database password |
| `JWT_PRIVATE_KEY_PATH` | `./keys/private.pem` | RS256 private key path |
| `JWT_PUBLIC_KEY_PATH` | `./keys/public.pem` | RS256 public key path |
| `SPRING_PROFILES_ACTIVE` | `dev` | Active profile (`dev` or `prod`) |
| `CORS_ALLOWED_ORIGINS` | `http://localhost:3000,...` | Comma-separated CORS origins |

Copy `.env.example` to `.env` and fill in production values.

## Project Structure

```
src/main/java/com/salonsaas/
├── SalonSaasApplication.java
├── shared/                    # Cross-cutting infrastructure (freely importable)
│   ├── audit/                 # BaseEntity with createdAt/updatedAt
│   ├── config/                # JPA, Async, OpenAPI, WebMVC config
│   ├── events/                # DomainEvent interface + DomainEventPublisher
│   ├── exception/             # GlobalExceptionHandler, RFC 7807 errors
│   ├── outbox/                # Transactional outbox pattern
│   ├── ratelimit/             # Bucket4j in-memory rate limiting
│   ├── security/              # JWT provider, auth filter, SecurityConfig
│   └── tenant/                # TenantContext (ThreadLocal), filters, interceptor
├── auth/                      # Authentication module
│   ├── api/                   # AuthController + DTOs  (PUBLIC)
│   ├── application/           # AuthService, UserLookupService interfaces (PUBLIC)
│   ├── domain/                # User, RefreshToken entities (INTERNAL)
│   ├── events/                # UserRegisteredEvent, UserLoggedInEvent (PUBLIC)
│   └── infrastructure/        # Repositories, service impls (INTERNAL)
└── tenant/                    # Tenant management module
    ├── api/                   # TenantController, PublicTenantController + DTOs (PUBLIC)
    ├── application/           # TenantService interface (PUBLIC)
    ├── domain/                # Tenant entity (INTERNAL)
    ├── events/                # TenantCreatedEvent (PUBLIC)
    └── infrastructure/        # TenantRepository, TenantServiceImpl (INTERNAL)
```

## Module Boundary Rules

These are enforced by ArchUnit tests that **fail the build** if violated:

1. **Public packages** (`api`, `application`, `events`): other modules CAN import
2. **Internal packages** (`domain`, `infrastructure`): other modules CANNOT import
3. **Cross-module sync communication**: only via interfaces in `application/`
4. **Cross-module async communication**: only via events in `events/`
5. **No cross-module database joins**: each module owns its DB schema
6. **`shared/`** is freely importable by all modules

## Database Schemas

| Schema | Owns |
|---|---|
| `tenant_schema` | `tenants` table |
| `auth_schema` | `users`, `refresh_tokens` tables + RLS policies |
| `shared_schema` | `outbox` table |

Row-level security on `auth_schema.users` enforces tenant isolation at the DB level. The `TenantInterceptor` sets `app.tenant_id` as a session variable before each request so RLS activates automatically.

## Auth Flow

- **Access token**: RS256 JWT, 15-minute TTL. Claims: `sub`, `tenant_id`, `email`, `user_type`, `jti`
- **Refresh token**: stored as SHA-256 hash in DB, delivered as `httpOnly` cookie
- **Account lockout**: 5 failed login attempts → 15-minute lockout
- **Refresh rotation**: each `/auth/refresh` invalidates the old token and issues a new one
