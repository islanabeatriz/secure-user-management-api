# UserHub — Secure User Management API

![Java 17](https://img.shields.io/badge/java-17-blue)
![Spring Boot 3.5.10](https://img.shields.io/badge/spring%20boot-3.5.10-brightgreen)
![Build](https://img.shields.io/badge/build-Maven-blue)
![License: MIT](https://img.shields.io/badge/license-MIT-yellow)

REST API for user management built with Java 17 and Spring Boot. It provides
user registration, JWT authentication, role-based authorization, input
validation, BCrypt password hashing and a concurrency-safe balance with a
transaction history.

## Features

- Public registration and login with **JWT** (stateless bearer tokens)
- Roles: `USER` and `ADMIN` — users can only access their own data
- BCrypt password hashing and a password policy (8–72 bytes, letters and digits)
- Case-insensitive, unique emails
- Balance credit/debit with **row locking** (no lost updates under concurrency)
  and a paginated **transaction history**
- **Optimistic locking** (`@Version`) to reject updates based on stale data
- Consistent errors in **RFC 7807** format (`application/problem+json`)
- Paginated listing for admins
- Schema versioned with **Flyway**; H2 for development, MySQL for production
- Swagger/OpenAPI documentation with bearer authentication
- Health check via Spring Boot Actuator
- Unit, integration and concurrency tests, with JaCoCo coverage report

## Tech stack

Java 17 · Spring Boot 3.5 (Web, Security, Data JPA, Validation, Actuator) ·
JJWT · Flyway · H2 · MySQL 8 · Springdoc OpenAPI · JUnit 5 / Mockito / MockMvc ·
JaCoCo · Maven Wrapper

## Running locally

Requirements: JDK 17 or newer.

```bash
git clone https://github.com/islanabeatriz/secure-user-management-api.git
cd secure-user-management-api
./mvnw spring-boot:run
```

The API starts at `http://localhost:8080` using the **`dev` profile** (default):

- in-memory H2 database — data is reset when the application stops;
- a development JWT secret;
- an admin account: `admin@userhub.local` / `Admin12345`.

To run the tests and generate the coverage report (`target/site/jacoco/index.html`):

```bash
./mvnw verify
```

### Production profile (MySQL)

```bash
docker compose up -d          # starts MySQL 8.4 on port 3306

export SPRING_PROFILES_ACTIVE=prod
export DB_URL=jdbc:mysql://localhost:3306/userhub
export DB_USERNAME=userhub
export DB_PASSWORD=userhub
export JWT_SECRET="$(openssl rand -base64 48)"   # at least 32 bytes
export ADMIN_EMAIL=admin@example.com              # optional: creates the first admin
export ADMIN_PASSWORD='ChangeMe123'               # optional
./mvnw spring-boot:run
```

| Variable | Required | Description |
| --- | --- | --- |
| `SPRING_PROFILES_ACTIVE` | – | `dev` (default) or `prod` |
| `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` | prod | MySQL connection |
| `JWT_SECRET` | prod | HMAC key, ≥ 32 bytes. The app refuses to start without it |
| `JWT_EXPIRATION` | – | Token lifetime (ISO-8601 duration), default `PT1H` |
| `ADMIN_EMAIL`, `ADMIN_PASSWORD` | – | Creates an admin account at startup if it does not exist |
| `SWAGGER_ENABLED` | – | Enables Swagger in `prod` (disabled by default) |

## API documentation

- Swagger UI: <http://localhost:8080/swagger-ui.html>
- OpenAPI JSON: <http://localhost:8080/v3/api-docs>

Use **Authorize** in Swagger UI and paste the `accessToken` returned by `/auth/login`.

## Endpoints

| Method | Endpoint | Access | Description | Success |
| --- | --- | --- | --- | --- |
| `POST` | `/users` | public | Register a user | `201 Created` |
| `POST` | `/auth/login` | public | Obtain a JWT | `200 OK` |
| `GET` | `/users/me` | authenticated | Current user | `200 OK` |
| `GET` | `/users?email=&page=&size=&sort=` | admin | List/filter users (paginated) | `200 OK` |
| `GET` | `/users/{id}` | owner or admin | Get a user | `200 OK` |
| `PATCH` | `/users/{id}` | owner or admin | Partially update a user | `200 OK` |
| `DELETE` | `/users/{id}` | owner or admin | Delete a user | `204 No Content` |
| `POST` | `/users/{id}/balance/credit` | admin | Add funds | `200 OK` |
| `POST` | `/users/{id}/balance/debit` | owner or admin | Withdraw funds | `200 OK` |
| `GET` | `/users/{id}/transactions` | owner or admin | Transaction history (paginated) | `200 OK` |
| `GET` | `/actuator/health` | public | Health check | `200 OK` |

### Register and log in

```bash
curl -i -X POST http://localhost:8080/users \
  -H "Content-Type: application/json" \
  -d '{"email":"ana@example.com","password":"Secret123","name":"Ana"}'

curl -X POST http://localhost:8080/auth/login \
  -H "Content-Type: application/json" \
  -d '{"email":"ana@example.com","password":"Secret123"}'
```

```json
{ "accessToken": "eyJhbGciOi...", "tokenType": "Bearer", "expiresIn": 3600 }
```

Send the token in the following requests:

```bash
TOKEN=eyJhbGciOi...
curl http://localhost:8080/users/me -H "Authorization: Bearer $TOKEN"
```

### Update a user

Only the fields sent are changed. A new `password` is hashed with BCrypt.

```bash
curl -X PATCH http://localhost:8080/users/2 \
  -H "Authorization: Bearer $TOKEN" -H "Content-Type: application/json" \
  -d '{"name":"Ana Silva","password":"NewSecret123"}'
```

### Balance

Amounts must be at least `0.01` with at most two decimal places. Credits
require an admin; debits fail with `422` when the balance is insufficient.

```bash
curl -X POST http://localhost:8080/users/2/balance/credit \
  -H "Authorization: Bearer $ADMIN_TOKEN" -H "Content-Type: application/json" \
  -d '{"amount":50.00}'

curl -X POST http://localhost:8080/users/2/balance/debit \
  -H "Authorization: Bearer $TOKEN" -H "Content-Type: application/json" \
  -d '{"amount":20.00}'

curl "http://localhost:8080/users/2/transactions?page=0&size=20" \
  -H "Authorization: Bearer $TOKEN"
```

Paginated responses have the shape:

```json
{ "content": [ ... ], "page": { "size": 20, "number": 0, "totalElements": 2, "totalPages": 1 } }
```

The maximum page size is 100.

## Errors

All errors use [RFC 7807](https://www.rfc-editor.org/rfc/rfc7807) (`application/problem+json`):

```json
{
  "type": "about:blank",
  "title": "Bad Request",
  "status": 400,
  "detail": "Validation failed",
  "instance": "/users",
  "errors": { "password": "Password must have 8 to 72 bytes and contain at least one letter and one digit" }
}
```

| Status | When |
| --- | --- |
| `400 Bad Request` | Invalid body, malformed JSON, invalid parameter |
| `401 Unauthorized` | Missing/invalid/expired token, wrong credentials |
| `403 Forbidden` | Authenticated, but not allowed (not the owner / not admin) |
| `404 Not Found` | User does not exist |
| `409 Conflict` | Email already registered, or the resource was modified concurrently |
| `422 Unprocessable Entity` | Insufficient balance |

## Security notes

- Passwords are hashed with BCrypt and never returned.
- Tokens are signed with HMAC-SHA; the subject is the user id. The user is
  reloaded on every request, so deleted accounts and role changes take effect
  immediately.
- Public registration always creates `USER` accounts; admins are created only
  through `ADMIN_EMAIL` / `ADMIN_PASSWORD`.
- Login takes the same time whether or not the email exists, so it does not
  reveal which emails are registered.

## Architecture

```text
Controller ──> Service ──> Repository ──> Database (H2 / MySQL, Flyway migrations)
    │             │
    │             └─> DTOs, mapper, domain exceptions
    │
    └─> Security filter (JWT) · @PreAuthorize · Bean Validation · ProblemDetail handler
```

```text
src/main/java/com/islanacarvalho/userhub
├── business/            # UserService, BalanceService, AuthService
├── controller/          # UserController, BalanceController, AuthController
└── infrastructure/
    ├── config/          # OpenAPI, clock, admin bootstrap
    ├── dto/             # request/response records
    ├── entities/        # User, BalanceTransaction, enums
    ├── exception/       # domain exceptions + GlobalExceptionHandler
    ├── mapper/
    ├── repository/
    ├── security/        # JWT, filter, SecurityConfig, authorization rules
    ├── util/
    └── validation/      # @StrongPassword
```

## License

Distributed under the [MIT License](LICENSE).
