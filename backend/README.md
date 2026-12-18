# ScholarMate API

Spring Boot 3.5 REST API for ScholarMate, backed by MySQL.

## Stack

- Java 17 or later (built and tested on JDK 17 and 25)
- Spring Boot 3.5: Web, Validation, Data JPA, Security
- JWT login tokens (jjwt), BCrypt password hashing
- MySQL 8
- Maven, through the included wrapper (`mvnw`), so no separate install is needed

## Setup

1. Copy `.env.example` to `.env` in this folder and fill in:
   - `DB_PASSWORD`: your local MySQL password.
   - `JWT_SECRET`: at least 32 bytes. Generate one with `openssl rand -base64 48`.
2. Start the API:

   ```bash
   ./mvnw spring-boot:run        # Windows: mvnw.cmd spring-boot:run
   ```

The API listens on http://localhost:8080 and creates the `scholarmate` database on first run. It refuses to start if `JWT_SECRET` is missing, too short, or the well-known example key from online tutorials.

Settings are read from real environment variables first, then from `.env`. Everything is listed in `.env.example`.

## Code layout

```text
src/main/java/com/scholarmate/
  config/       security and CORS
  controller/   REST endpoints
  dto/          request and response bodies
  entity/       JPA entities
  exception/    error types and the global error handler
  repository/   Spring Data repositories
  security/     JWT creation, validation and the request filter
  service/      business logic
```

## Endpoints

Every endpoint except signup and login needs an `Authorization: Bearer <token>` header.

| Method | Path | Purpose |
| --- | --- | --- |
| POST | `/api/auth/signup` | Create a student account |
| POST | `/api/auth/login` | Log in and receive a token |
| GET | `/api/auth/me` | The logged-in user |
| POST | `/api/students/profile` | Create the logged-in student's profile |
| GET, PUT | `/api/students/profile/me` | Read or update that profile |
| GET | `/api/scholarships?query=&educationLevel=&category=&maxFamilyIncome=` | Search scholarships |
| GET | `/api/scholarships/{id}` | One scholarship |
| POST, GET | `/api/students/me/applications` | Apply, or list my applications |
| PATCH | `/api/applications/{id}/status` | Change an application's status (admin only) |
| GET | `/api/students/me/dashboard` | Dashboard summary |

The older `/api/students/{studentId}/...` routes still exist and check that the ID belongs to the logged-in student. They will be removed in Phase 1 (see `PLAN.md`) in favour of the `/me` routes.

## Tests

```bash
./mvnw test
```

Unit tests cover signup and login, the auth controller, and token creation and validation, including refusing weak or missing secrets.
