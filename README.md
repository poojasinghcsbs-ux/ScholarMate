# ScholarMate

ScholarMate helps students in India find scholarships they qualify for and keep track of them through to renewal. A student fills in one profile. ScholarMate checks it against each scholarship's rules and explains which rules pass and which fail. It also tracks applications and reminds the student before deadlines and renewal dates.

Major Project-I, B.Tech (Computer Science and Business Systems), School of Information Technology, RGPV Bhopal, July–December 2026.

## Status

The project is being built in phases; see [PLAN.md](PLAN.md) for the full plan and progress.

Working today:

- Student signup and login (BCrypt-hashed passwords, JWT).
- Student profile: create, view and update.
- Scholarship search and detail pages.
- Applying to a scholarship and viewing application history; admins can change an application's status.
- A dashboard with application counts and upcoming deadlines.

Next up: the real scholarship data with structured eligibility rules, the eligibility engine, and reminders.

## Repository layout

```text
frontend/   Next.js 16 web app (React 19)
backend/    Spring Boot 3.5 REST API (Java 17+, MySQL, Spring Security, JWT)
PLAN.md     Project plan and progress
```

## Running it locally

You need Node.js 20.9 or later, JDK 17 or later, and MySQL 8.

**1. Backend** (http://localhost:8080)

```bash
cd backend
cp .env.example .env      # then set DB_PASSWORD and JWT_SECRET
./mvnw spring-boot:run    # on Windows: mvnw.cmd spring-boot:run
```

The API refuses to start without a `JWT_SECRET` of at least 32 bytes. Generate one with `openssl rand -base64 48`. The database `scholarmate` is created on first run.

**2. Frontend** (http://localhost:3000)

```bash
cd frontend
cp .env.example .env.local
npm install
npm run dev
```

## Checks

```bash
cd backend && ./mvnw test           # backend unit tests
cd frontend && npm run lint         # frontend lint
cd frontend && npm run build        # production build
```

## Team

| Name | Enrolment number |
| --- | --- |
| Aparna Singh | 0002CB231013 |
| Astha Dubey | 0002CB231017 |
| Pooja Singh | 0002CB231052 |
| Shristi Tamrakar | 0002CB231066 |

Guide: Mr. Gajendra Kumar Ahirwar. Co-guide: Mr. Vivek Sharma.

## Contributing

Work on a branch named after the change (for example `feature/eligibility-engine`), open a pull request into `main`, and get one review before merging. Never commit `.env` files or real student data.
