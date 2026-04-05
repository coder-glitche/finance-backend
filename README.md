# Finance Data Processing and Access Control Backend

A microservices backend for a finance dashboard system built with **Java 17 + Spring Boot 3.2 + Spring Cloud Gateway**.

---

## Architecture

```
┌─────────────────────────────────────────────────────────────┐
│                     Client / Frontend                       │
└──────────────────────────┬──────────────────────────────────┘
                           │  HTTP :8080
                           ▼
┌─────────────────────────────────────────────────────────────┐
│                    API Gateway  (:8080)                      │
│   • JWT validation (reject invalid/missing tokens)          │
│   • Injects X-User-Id, X-Username, X-User-Role headers      │
│   • Routes /api/auth/**  /api/users/**  → user-service      │
│           /api/transactions/**  /api/dashboard/** → finance │
└──────────┬──────────────────────────────────┬───────────────┘
           │ :8081                            │ :8082
           ▼                                  ▼
┌─────────────────────┐          ┌────────────────────────────┐
│   User Service      │          │     Finance Service        │
│  Auth + User CRUD   │          │  Transactions + Dashboard  │
│  H2 in-memory DB    │          │  H2 in-memory DB           │
└─────────────────────┘          └────────────────────────────┘
```

### Services

| Service | Port | Responsibility |
|---------|------|----------------|
| `api-gateway` | 8080 | Single entry point. Validates JWT, injects user context headers, routes requests. |
| `user-service` | 8081 | User registration/login, JWT issuance, user management (CRUD + status). |
| `finance-service` | 8082 | Financial records CRUD, filtering, pagination, dashboard analytics. |

---

## Tech Stack

- **Java 17**, **Spring Boot 3.2.3**
- **Spring Cloud Gateway 2023.0.0** (reactive / WebFlux)
- **Spring Data JPA** + **H2** (in-memory, zero setup)
- **Spring Security 6** (stateless JWT + header-based auth)
- **JJWT 0.12.3** (HS256 signed tokens)
- **Bean Validation** (Jakarta Validation)
- **Lombok**
- **JUnit 5 + Mockito** (unit tests)
- **Maven multi-module** build

---

## Prerequisites

- Java 17+
- Maven 3.8+

No database installation needed — H2 runs in-memory.

---

## Running Locally

### Option 1 — Start each service manually (recommended for development)

Open three terminals:

```bash
# Terminal 1 — User Service
cd finance-backend/user-service
mvn spring-boot:run

# Terminal 2 — Finance Service
cd finance-backend/finance-service
mvn spring-boot:run

# Terminal 3 — API Gateway
cd finance-backend/api-gateway
mvn spring-boot:run
```

### Option 2 — Build all JARs then start

```bash
cd finance-backend
mvn clean package -DskipTests

java -jar user-service/target/user-service-1.0.0.jar &
java -jar finance-service/target/finance-service-1.0.0.jar &
java -jar api-gateway/target/api-gateway-1.0.0.jar
```

### Option 3 — Docker Compose

```bash
cd finance-backend
mvn clean package -DskipTests
docker-compose up --build
```

All API calls go through the gateway at **http://localhost:8080**.

---

## Default Seed Data

The User Service seeds three accounts on startup:

| Username | Password    | Role    |
|----------|-------------|---------|
| admin    | admin123    | ADMIN   |
| analyst  | analyst123  | ANALYST |
| viewer   | viewer123   | VIEWER  |

The Finance Service seeds 10 sample transactions spanning the last two months.

---

## API Reference

All endpoints are accessed through the gateway: `http://localhost:8080`.

### Authentication

#### POST `/api/auth/register`
Register a new user (public).

```json
{
  "username": "alice",
  "email": "alice@example.com",
  "password": "secret123",
  "role": "ANALYST"
}
```

#### POST `/api/auth/login`
Authenticate and receive a JWT (public).

```json
{ "username": "admin", "password": "admin123" }
```

**Response:**
```json
{
  "success": true,
  "data": {
    "accessToken": "eyJhbGci...",
    "tokenType": "Bearer",
    "expiresIn": 86400,
    "user": { "id": 1, "username": "admin", "role": "ADMIN", ... }
  }
}
```

Use the token in subsequent requests:
```
Authorization: Bearer <accessToken>
```

---

### User Management (ADMIN only)

| Method | Path | Description |
|--------|------|-------------|
| GET | `/api/users` | List all users |
| GET | `/api/users/{id}` | Get user by ID (ADMIN or self) |
| PUT | `/api/users/{id}` | Update email / password / role / status |
| PATCH | `/api/users/{id}/status` | Toggle ACTIVE / INACTIVE |
| DELETE | `/api/users/{id}` | Delete user |

**PATCH status body:**
```json
{ "status": "INACTIVE" }
```

---

### Financial Records

| Method | Path | Roles | Description |
|--------|------|-------|-------------|
| POST | `/api/transactions` | ANALYST, ADMIN | Create a record |
| GET | `/api/transactions` | ALL | List with filters + pagination |
| GET | `/api/transactions/{id}` | ALL | Get by ID |
| PUT | `/api/transactions/{id}` | ANALYST (own), ADMIN | Update |
| DELETE | `/api/transactions/{id}` | ADMIN | Soft-delete |

#### Create / Update body
```json
{
  "amount": 1500.00,
  "type": "INCOME",
  "category": "Freelance",
  "date": "2025-04-01",
  "notes": "Design project"
}
```

#### List query parameters

| Param | Type | Description |
|-------|------|-------------|
| `type` | `INCOME` \| `EXPENSE` | Filter by type |
| `category` | string | Partial, case-insensitive match |
| `startDate` | `yyyy-MM-dd` | Records on or after |
| `endDate` | `yyyy-MM-dd` | Records on or before |
| `page` | int (default 0) | 0-based page number |
| `size` | int (default 20, max 100) | Page size |

Example:
```
GET /api/transactions?type=EXPENSE&category=rent&startDate=2025-01-01&page=0&size=10
```

---

### Dashboard Analytics

| Method | Path | Roles | Description |
|--------|------|-------|-------------|
| GET | `/api/dashboard/summary` | ALL | Totals, category breakdown, recent 10 transactions |
| GET | `/api/dashboard/trends/monthly?months=6` | ANALYST, ADMIN | Monthly income vs expenses |
| GET | `/api/dashboard/categories` | ALL | Per-category totals for income and expenses |

#### Sample summary response
```json
{
  "totalIncome": 13300.00,
  "totalExpenses": 3268.25,
  "netBalance": 10031.75,
  "incomeByCategory": [
    { "category": "Salary",    "total": 10000.00 },
    { "category": "Freelance", "total": 2300.00  }
  ],
  "expensesByCategory": [
    { "category": "Rent",       "total": 2400.00 },
    { "category": "Groceries",  "total": 771.25  }
  ],
  "recentTransactions": [ ... ]
}
```

---

## Access Control Matrix

| Action | VIEWER | ANALYST | ADMIN |
|--------|--------|---------|-------|
| Login / Register | ✓ | ✓ | ✓ |
| View transactions | ✓ | ✓ | ✓ |
| Dashboard summary | ✓ | ✓ | ✓ |
| Category breakdown | ✓ | ✓ | ✓ |
| Monthly trends | ✗ | ✓ | ✓ |
| Create transaction | ✗ | ✓ | ✓ |
| Update own transaction | ✗ | ✓ | ✓ |
| Update any transaction | ✗ | ✗ | ✓ |
| Delete transaction (soft) | ✗ | ✗ | ✓ |
| Manage users | ✗ | ✗ | ✓ |

Access control is enforced at **two layers**:
1. **API Gateway** — rejects requests without a valid JWT before they reach any service.
2. **Finance Service / User Service** — checks the role from the `X-User-Role` header inside each endpoint and throws `403 Forbidden` for unauthorised operations.

---

## Error Responses

All errors follow a consistent envelope:

```json
{
  "success": false,
  "message": "Description of the error"
}
```

| Status | Meaning |
|--------|---------|
| 400 | Validation failure (field errors included in `data`) |
| 401 | Missing or invalid JWT |
| 403 | Authenticated but insufficient role |
| 404 | Resource not found |
| 409 | Conflict (duplicate username/email) |
| 500 | Unexpected server error |

---

## Running Tests

```bash
# All tests
mvn test

# Single service
cd user-service && mvn test
cd finance-service && mvn test
```

---

## H2 Console (development only)

| Service | URL |
|---------|-----|
| user-service | http://localhost:8081/h2-console  (JDBC URL: `jdbc:h2:mem:userdb`) |
| finance-service | http://localhost:8082/h2-console  (JDBC URL: `jdbc:h2:mem:financedb`) |

---

## Design Decisions and Trade-offs

### Why microservices?
Separating user management from financial records keeps each service independently deployable and makes the access boundary explicit — user-service owns identity, finance-service owns money data.

### Stateless JWT via gateway headers
The gateway validates the JWT once, then forwards `X-User-Id / X-User-Role / X-Username` headers. Downstream services trust these headers instead of re-parsing the token, which avoids duplicating JWT logic and keeps services decoupled from the auth mechanism.

### H2 in-memory database
Zero-setup for evaluation. The `ddl-auto: create-drop` strategy rebuilds the schema on every restart and the `DataInitializer` re-seeds default data, making the project immediately runnable. Switching to PostgreSQL or MySQL requires only changing the datasource config and adding the driver dependency.

### Soft delete
Transactions are never physically removed — `deleted = true` hides them from queries. This preserves audit history and is safer than hard deletes in a financial context.

### Analyst ownership rule
Analysts can create and edit their own transactions but not others'. Admins have unrestricted write access. This mirrors a real-world finance team where individual contributors own their entries.

### Pagination with sensible cap
The transaction list endpoint defaults to 20 records per page and caps at 100 to prevent accidentally pulling the entire table.

### Known limitations / future improvements
- No service discovery (Eureka / Consul) — services are wired by static host:port; easy to add with `spring-cloud-starter-netflix-eureka-client`.
- No distributed tracing (Zipkin/Sleuth) — useful for debugging cross-service calls.
- H2 data is lost on restart — swap for a persistent database for a long-lived environment.
- JWT secret is hardcoded in config — should come from a secrets manager (Vault, AWS Secrets Manager) in production.
- Rate limiting not implemented — Spring Cloud Gateway supports `RequestRateLimiter` with Redis.
