# ScholarMate API

Spring Boot 3.5 REST API for ScholarMate, backed by MySQL.

## Stack

- Java 17 or later (built and tested on JDK 17 and 25)
- Spring Boot 3.5: Web, Validation, Data JPA, Security
- Flyway for database changes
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

The API listens on http://localhost:8080. On first run it creates the `scholarmate` database and Flyway creates the tables. It refuses to start if `JWT_SECRET` is missing, too short, or the well-known example key from online tutorials.

Settings are read from real environment variables first, then from `.env`. Everything is listed in `.env.example`.

### Trying it without MySQL

```bash
./mvnw spring-boot:test-run
```

This starts the same API on an in-memory database (H2) with a development-only JWT key. Data is lost when it stops. Use it for frontend work, never for a deployment.

## Database changes

Tables are created and changed only by the SQL files in `src/main/resources/db/migration` (`V1__initial_schema.sql`, then `V2__...`, and so on). Flyway runs new files at startup and records them in `flyway_schema_history`. Hibernate only checks that the entities match the tables, and the API stops at startup if they don't.

- To change a table, add a new migration file. Never edit one that is already on `main`.
- `V1` creates the tables, `V2` adds scholarship rules and documents, `V3` loads the 61 verified scholarships (2026-27), each with the official source it was checked against, `V4` adds application tracking, status history, checklists and the document locker, `V5` adds notifications, email settings and renewals.

### Reminders and email

A daily job (8 am India time, and a minute after each start so a missed day is caught up) creates deadline reminders, new-match alerts and renewal reminders. Each notification has a key that is unique per user in the database, so running the job twice never sends anything twice.

Email goes through [Resend](https://resend.com). Set `RESEND_API_KEY` and `EMAIL_FROM` (an address on a domain verified in Resend) to switch it on; `FRONTEND_URL` is used for links in emails. Without a key nothing is emailed and notifications still appear in the app. `REMINDERS_ENABLED=false` turns the job off, for example on a second server; `REMINDERS_CRON` changes when it runs.

### Uploaded documents

Students' documents are saved in the folder set by `DOCUMENTS_DIR` (default `./data/documents`, which git ignores). Files get random names; the original name is kept only in the database. Keep the folder out of any web server's reach and back it up with the database. On a host whose disk is wiped on restart (Render's free plan), mount a persistent disk and point `DOCUMENTS_DIR` at it, or uploads are lost.

- **If you ran the API before Phase 1**, your local database was made by Hibernate and Flyway will refuse it. Drop it once, and it is recreated on the next start: `DROP DATABASE scholarmate;`

## Accounts and roles

- Signup always creates a `STUDENT` account, with an empty profile.
- There is no admin signup, on purpose: signing up doesn't prove you own the email address. To make an admin, sign up normally, then change the role in the database:
  `UPDATE users SET role = 'ADMIN' WHERE email = '...';` and log in again.
- For the in-memory dev run, set `DEV_ADMIN_PASSWORD` (8+ characters) before `./mvnw spring-boot:test-run` to get an admin account `admin@example.test` with that password.
- Passwords: 8 to 100 characters with at least one letter and one number, stored as BCrypt hashes.
- Five wrong passwords in a row lock the account for 15 minutes. Each network address may also try at most 30 logins per 15 minutes and create at most 10 accounts per hour. Both answer `429` with a `Retry-After` header.
- Behind a proxy (Render, nginx), set `FORWARD_HEADERS_STRATEGY=framework` so these limits see the visitor's address rather than the proxy's.

## Errors

Every error has the same JSON shape:

```json
{
  "timestamp": "2026-12-19T10:15:30",
  "status": 400,
  "error": "Bad Request",
  "message": "Please correct the highlighted fields.",
  "validationErrors": { "cgpa": "CGPA must be between 0 and 10" }
}
```

`validationErrors` appears only for form errors, keyed by field name.

## Code layout

```text
src/main/java/com/scholarmate/
  config/       security and CORS
  controller/   REST endpoints
  dto/          request and response bodies
  entity/       JPA entities
  exception/    error types and the global error handler
  repository/   Spring Data repositories
  security/     JWT, the request filter and the login rate limiter
  service/      business logic
  validation/   custom checks (Indian states and union territories)
src/main/resources/db/migration/   Flyway SQL migrations
```

## Endpoints

Every endpoint except signup, login and the scholarship list and details needs an `Authorization: Bearer <token>` header.

Scholarship filters: `level` (`CLASS_11_12`, `DIPLOMA`, `UNDERGRADUATE`, `POSTGRADUATE`, `DOCTORATE`), `category` (`GENERAL`, `EWS`, `OBC`, `SC`, `ST`), `state` (state or UT name), `providerType` (`CENTRAL_GOVT`, `STATE_GOVT`, `PRIVATE`), `openOnly=true`, `sort` (`DEADLINE`, `AMOUNT`, `TITLE`). Signed in, also `eligibleOnly=true` and `sort=MATCH`; a guest asking for these gets 401. A scholarship with no rule on level, category or state is open to all, so it matches any value of that filter.

With an `Authorization` header, every scholarship in the list and details also carries `match`: the student's `status` (`ELIGIBLE`, `MAYBE`, `NOT_ELIGIBLE`), `score` (0-100), `toConfirm` (the "only for" condition, if any) and `checks`, one per rule, each `MET`, `NOT_MET` or `UNKNOWN` with the student's value and the reason. The rules are checked by `eligibility/EligibilityEngine`.

| Method      | Path                                                                         | Purpose                                                                                           |
| ----------- | ---------------------------------------------------------------------------- | ------------------------------------------------------------------------------------------------- |
| POST        | `/api/auth/signup`                                                           | Create a student account                                                                          |
| POST        | `/api/auth/login`                                                            | Log in and receive a token                                                                        |
| GET         | `/api/auth/me`                                                               | The logged-in user                                                                                |
| GET, PUT    | `/api/students/me/profile`                                                   | Read or save the logged-in student's profile                                                      |
| GET         | `/api/scholarships?q=&level=&category=&state=&providerType=&openOnly=&sort=` | Search scholarships (no login needed)                                                             |
| GET         | `/api/scholarships/{slug}`                                                   | One scholarship with its rules and documents (no login needed)                                    |
| POST, GET   | `/api/students/me/applications`                                              | Track a scholarship (`{scholarshipId}`), or list mine with checklists and history                 |
| PUT, DELETE | `/api/students/me/applications/{id}`                                         | Update status, date applied, application number, notes; or stop tracking                          |
| PUT         | `/api/students/me/applications/{id}/checklist/{position}`                    | Tick a document (`{ready, documentId}`)                                                           |
| GET, POST   | `/api/students/me/documents`                                                 | List my documents, or upload one (multipart `file`, optional `title`): PDF, JPG or PNG up to 5 MB |
| DELETE      | `/api/students/me/documents/{id}`                                            | Delete a document (its checklist items become not ready)                                          |
| POST        | `/api/students/me/documents/{id}/link`                                       | A link that opens the document for 5 minutes                                                      |
| GET         | `/api/documents/{id}/file?expires=&signature=`                               | Open a document (no login; the signed link is the permission)                                     |
| GET         | `/api/notifications`                                                         | My latest 50 notifications                                                                        |
| GET         | `/api/notifications/unread-count`                                            | `{unread}`                                                                                        |
| POST        | `/api/notifications/{id}/read`, `/api/notifications/read-all`                | Mark read                                                                                         |
| GET, PUT    | `/api/notifications/settings`                                                | Email settings; `emailAvailable` says whether this server sends email                             |
| GET         | `/api/students/me/renewals`                                                  | Renewals of my awarded scholarships                                                               |
| POST        | `/api/students/me/renewals/{id}/renewed`, `/{id}/stop`                       | "I've renewed it" (`{renewedOn}`) adds next year; stop ends reminders                             |
| POST        | `/api/admin/reminders/run`                                                   | Run the daily job now (admin only)                                                                |
| GET         | `/api/admin/analytics`                                                       | Counts for the admin overview (admin only, as are all `/api/admin` routes)                        |
| GET, POST   | `/api/admin/scholarships`                                                    | All scholarships, including closed ones; add one                                                  |
| GET, PUT    | `/api/admin/scholarships/{id}`                                               | One scholarship with its rules; save changes (400 lists every problem in `validationErrors`)      |
| POST        | `/api/admin/scholarships/{id}/close`, `/{id}/reopen`                         | Hide from students or show again                                                                  |
| GET         | `/api/admin/rule-options`                                                    | Fields, operators and allowed values for rules                                                    |
| GET         | `/api/admin/applications?status=`                                            | Tracked applications, newest change first                                                         |
| GET         | `/api/admin/exports/{students,applications,scholarships}.csv`                | CSV exports with no contact details                                                               |
| PATCH       | `/api/applications/{id}/status`                                              | Change an application's status (admin only)                                                       |
| GET         | `/api/students/me/dashboard`                                                 | Dashboard summary                                                                                 |
| GET         | `/api/students/me/recommendations`                                           | Scholarships that aren't closed, grouped: `eligible`, `maybe`, `almost` (missed by one number)    |

Student routes all use `/me`: the student is taken from the token, never from an id in the URL, so no student can reach another's data.

## Tests

```bash
./mvnw test
```

- Unit tests: signup and login (the lock and per-network limits), JWT, the eligibility engine, application status history, renewals (when they start, end and repeat), the daily reminder job (which reminders go out, their keys, skipping closed scholarships, one failure not stopping the rest), validation of the sign-up, profile and admin scholarship forms, CSV export and document links.
- Integration tests run the whole app on H2 with the real Flyway migrations: accounts, profile, scholarships, recommendations, applications and documents, notifications and reminders, and the admin area.
- `MySqlIntegrationTest` runs the app on a real MySQL 8.4 in Docker (Testcontainers): every migration, the main student flow, Indian-script text, and MySQL's own constraints. It is skipped when Docker isn't running; CI always runs it.

Nothing else needs to be installed: H2 is in memory and Docker is optional.
