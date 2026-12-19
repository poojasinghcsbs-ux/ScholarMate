# ScholarMate: project plan

Last updated: 18 December 2026

This file records where the project stands, what is still missing, and the order we will build it in. It replaces the earlier per-member notes in `backend/README.md`. Update it when a phase is finished.

## 1. Where we are

Two pieces of work exist.

**This repository** (Pooja, Shristi, Sep to Dec 2026):

- **Next.js frontend** (now in `frontend/app/`): login, signup, profile, dashboard, scholarship list and detail pages, applications, deadlines, renewals, notifications, settings. Login, signup, profile and the dashboard call the backend; the other pages use six hard-coded scholarships from `app/lib/scholarships.js`.
- **Spring Boot 3.4 backend** in `backend/` (Java 17, MySQL, JPA):
  - signup and login with BCrypt passwords and JWT;
  - student profile create, read and update;
  - scholarship search and detail;
  - applying, application history and status changes (status changes are admin-only);
  - a student dashboard summary.
- **Static HTML prototypes** at the repository root (`dashboard.html`, `explore-scholarships.html`, and about 40 CSS/JS files, including several `*-fixes.css` and `*-redesign.css` versions). The Next.js pages replaced them.
- **Tests:** three backend test classes (auth controller, auth service, JWT service). No CI.

**The working prototype** (Aparna, built separately in Next.js and MongoDB, passing CI):

- **Rule-based eligibility engine.** Each scholarship has structured rules (field, operator, value, must-meet or not, weight). For every student it answers "eligible", "maybe" or "not eligible", gives a score, and explains each rule in plain language ("Must be ₹2,50,000 or less. Yours is ₹3,00,000.").
- **61 real 2026-27 scholarships,** each checked against its official source: 25 central schemes on NSP, 25 State/UT post-matric schemes, 10 Madhya Pradesh schemes and 1 private trust.
  - Conditions the profile cannot check (for example, children of RPF staff) are kept as "Only for" notes.
  - Schemes without announced dates say so.
- **Recommendations:** "Recommended", "Might fit" and "Almost eligible" (fails exactly one rule).
- **Applications:**
  - Students track applications they made elsewhere.
  - They can apply inside the app with a statement and document uploads. Uploads are checked by file content and stored privately on Cloudinary.
  - Admins review applications with an eligibility snapshot.
- **Deadline and renewal reminders:** a daily job sends in-app and email reminders (30, 7 and 1 days before), alerts students to new matches, and runs a yearly renewal cycle with the scholarship's conditions.
- **Admin area:**
  - scholarship create and edit, with a rule editor;
  - an application review queue;
  - analytics charts with table views;
  - CSV exports.
- **Hardening and tests:**
  - security headers, login rate limiting and an account lockout;
  - 76 unit tests and 16 browser tests, run in GitHub Actions on every push;
  - a deployment guide.

The prototype is the reference for behaviour. This repository is the codebase we keep and present.

## 2. Problems to fix in this repository

| Area       | Problem                                                                                                                                                             | Fix                                                                                                                |
| ---------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------- | ------------------------------------------------------------------------------------------------------------------ |
| Security   | `application.yml` ships a default JWT secret, a well-known example key. Anyone can sign tokens if it is not overridden.                                             | Remove the default and refuse to start without `JWT_SECRET`.                                                       |
| Security   | No limit on login attempts.                                                                                                                                         | Add a per-account and per-IP limit with a temporary lockout.                                                       |
| Data       | Scholarship eligibility is free text plus one income field, so nothing can be checked automatically.                                                                | Store structured eligibility rules (section 4, phase 2).                                                           |
| Data       | The frontend shows six hard-coded scholarships with 2025 deadlines, some amounts not matching the official schemes, and company logos we have no permission to use. | Load the 61 verified scholarships from the API and drop the logos.                                                 |
| Matching   | "AI match" is a fixed formula (55 plus bonuses, capped at 96). It can call a student a 90% match for a scheme they cannot apply to.                                 | Replace it with the rule engine. Show real reasons, not a percentage alone.                                        |
| Schema     | `ddl-auto: update` changes tables silently. User and profile are linked only by email.                                                                              | Use Flyway migrations. Give `student_profiles` a `user_id` foreign key.                                            |
| Workflow   | Application status has only PENDING, SUBMITTED, APPROVED, REJECTED.                                                                                                 | Use SAVED, APPLIED, UNDER_REVIEW, APPROVED, REJECTED, DISBURSED, WITHDRAWN, with rules for who may move each step. |
| Repository | About 40 prototype files sit in the root next to the real app, including duplicates (`login.css`, `loginn.css`, `login-reference.css`).                             | Move the app to `frontend/`. Delete the prototypes (they stay in git history).                                     |
| Frontend   | The greeting always says "Good Evening". Several pages are 3-line placeholders.                                                                                     | Time-based greeting. Build out every page in phase 7.                                                              |
| Docs       | The README lists Python ML, Docker, PostgreSQL and cloud deployment, none of which exist.                                                                           | Rewrite it to describe what is actually built.                                                                     |
| Quality    | No CI, so nothing checks a pull request before it is merged.                                                                                                        | Add GitHub Actions in phase 8.                                                                                     |

## 3. Architecture we are keeping

```text
frontend/   Next.js (App Router), talks to the API with a JWT
backend/    Spring Boot 3, REST API, Spring Security + JWT, JPA, Flyway
database    MySQL 8
jobs        Spring @Scheduled, daily at 09:00 IST
email       Resend (HTTP API) or any SMTP server
files       Cloudinary, private uploads with short-lived links
```

The prototype's logic is ported to Java, not copied in. Its JavaScript is the specification, and its unit tests become JUnit tests with the same cases.

## 4. Phases

Each phase is built on its own branch (`feature/phase-N-...`), merged to `main` through a pull request once its tests pass, and this file is updated.

Frontend pages are rebuilt together with the backend phase that feeds them, so every phase ends with pages that work end to end:

| Phase | Backend                             | Pages rebuilt in the same phase              |
| ----- | ----------------------------------- | -------------------------------------------- |
| 1     | Accounts, roles, profile, errors    | Login, Signup, Profile                       |
| 2     | Scholarship data, search            | Scholarship list, scholarship details        |
| 3     | Eligibility engine, recommendations | Dashboard, Recommendations                   |
| 4     | Applications, documents             | My Applications                              |
| 5     | Reminders, notifications, renewals  | Notifications, Deadlines, Renewals, Settings |
| 6     | Admin area                          | Admin pages                                  |
| 7     | —                                   | Final pass over every page                   |

### Phase 0: clean-up and ground rules (done, on `main`)

- [x] Move the Next.js app into `frontend/` and delete the root-level HTML prototypes.
- [x] Single `.gitignore`, `.gitattributes`, `.editorconfig`, and an `.env.example` for each app.
- [x] Remove the default JWT secret. The API now refuses to start without a strong one (4 new tests).
- [x] Upgrade Next.js 15.4 to 16.5 (15.4 had a critical security advisory) and Spring Boot 3.4 to 3.5 (3.4 is out of support and its test libraries fail on JDK 25).
- [x] Add the Maven Wrapper, ESLint and Prettier; format the frontend code.
- [x] Remove the duplicate CORS configuration.
- [x] Rewrite the READMEs to describe what exists.
- [x] Branch per phase, pull request into `main`, one review before merge.
- [ ] Fix the five React lint errors (state copied from browser storage inside effects). Each is fixed when its page is rebuilt.

### Phase 1: accounts and profile (done, branch `feature/phase-1-foundation`)

- [x] Flyway migration `V1` creates every table; Hibernate only validates (`ddl-auto: validate`). Checked on MySQL 8.4 and H2.
- [x] `User` has role STUDENT or ADMIN. `StudentProfile` belongs to a `User` and is created at signup.
- [x] Profile fields the rules need:
  - academic: level, course, institution, year, CGPA (out of 10), Class 10/12 percentages;
  - personal: gender, category, state of domicile (fixed list of 36), disability, minority status;
  - financial: annual family income in rupees.
- [x] One error format for every endpoint, with field errors; broken JSON and unknown values are 400, never 500.
- [x] `{studentId}` endpoints removed. Profile, applications and dashboard are `/me` only.
- [x] Login safety: 15-minute lock after 5 wrong passwords in a row; 30 logins per 15 minutes and 10 signups per hour per network; passwords need 8+ characters with a letter and a number.
- [x] `./mvnw spring-boot:test-run` runs the API on an in-memory database for frontend work.
- [x] Pages: Login, Signup (live password rules, show/hide, field errors), Profile in three steps with saved progress. Expired sessions return to login and then to the page the student was on.
- [x] Tests: 40 backend tests (unit and integration).

### Phase 2: scholarship data (done, branch `features`)

- [x] `scholarship_rules` table: field, operator (`GTE`, `LTE`, `EQ`, `IN`, `NOT_IN`, `BOOL`), values (JSON array), label, must-meet, weight.
- [x] Scholarship fields: slug, provider type, opening date, deadline (empty for "not announced"), amount text and yearly amount value, required documents, apply link, official source link, "Only for" note, renewable flag and renewal notes.
- [x] The 61 verified scholarships seeded by Flyway migration `V3` (199 rules, 333 documents). A test checks every rule against the profile's value lists. Checked on MySQL 8.4.
- [x] Profile gets a BPL card field, used by one scheme's rules.
- [x] Public search API: text, level, category, state, provider type, open now; sort by closing date, amount or name. Status (open, upcoming, not announced, closed) uses the date in India.
- [x] Pages: scholarship list (filters kept in the page address) and details (overview, eligibility, documents, how to apply, official source, track in My Applications).
- [x] "Only ones I qualify for" and sorting by best match: moved to phase 3, which needed the eligibility engine, and done there.

### Phase 3: eligibility engine and recommendations (done, branch `features`)

- [x] `EligibilityEngine` (plain Java, no database): each rule met, not met or unknown, with a plain-language reason using the student's own value ("Must be ₹2,50,000 or less; your family income is ₹2,80,000."); overall status (eligible, maybe, not eligible) and weighted score.
- [x] A scholarship's "only for" note can't be checked from a profile, so it is shown as a condition to confirm, and those scholarships are listed after the others.
- [x] The prototype's engine test cases ported to JUnit, plus service and API tests (70 backend tests).
- [x] `GET /api/students/me/recommendations`: scholarships that aren't closed, in three groups: you qualify, could qualify (profile missing details), just missed (one limit on marks, income or year).
- [x] Signed in, the scholarship list and details carry the student's match; the list can keep only eligible ones and sort by best match.
- [x] Pages: Recommendations and Dashboard rebuilt on the API; Eligibility tab shows each rule ticked or crossed with the reason. Placeholder scholarship data removed.

### Phase 4: applications and documents (done, branch `features`)

- [x] Track an application made on the official portal: status (planning, applied, under review, awarded, not selected, withdrawn), date applied, the portal's application number, notes. Stop tracking removes it.
- [x] Each application gets a checklist copied from its scholarship's required documents; the student ticks items or attaches a document from their locker.
- [x] Document locker. Upload checks: file type read from the bytes (PDF, JPG, PNG only), 5 MB limit, at most 25 files, random file names in a private folder, opened only through signed links that expire after 5 minutes.
- [x] Status history table: every change records from, to, who (student or admin) and when. Migration `V4` converts existing applications and gives each its first history row (checked on MySQL 8.4).
- [ ] In-app application (statement, submit only when eligible): not built. None of the 61 scholarships accept applications through ScholarMate; all are applied for on official portals, so a Submit button would mislead students. Revisit in phase 6 if providers can list scholarships that accept applications here.

### Phase 5: reminders, notifications and renewals (done, branch `features`)

- [x] `notifications` table and API: list, unread count (badge in the sidebar and top bar), mark one or all read.
- [x] Daily job at 8 am India time, and a minute after start-up to catch up:
  - deadline reminders at 30, 7 and 1 days for applications still to be made; each has a key that is unique per student, so nothing is sent twice, and after a missed day only the latest reminder goes out;
  - new-match alerts: one notification listing scholarships the student newly qualifies for (never ones already announced or tracked);
  - renewal reminders a month and a week before, and once when overdue.
- [x] Email through Resend with a plain HTML template (text escaped), sent after the change is saved; failures are retried by the next run for two days. Four email settings per student. Without `RESEND_API_KEY` nothing is emailed and the app still works.
- [x] Marking a renewable scholarship Awarded starts its renewals (due date estimated a year after its last date); "I've renewed it" adds next year; "Stop renewing" ends reminders. Undoing an award removes renewals not yet done.
- [x] A status change by an admin notifies the student. Admins can run the daily job by hand (`POST /api/admin/reminders/run`).
- [x] Pages: Notifications, Deadlines (applications, renewals and matches closing soon, in date order), Renewal Tracking, Settings.

### Phase 6: admin area (done, branch `features`)

- [x] Scholarship create, edit, close (hidden from students, reminders stop, nothing deleted) and reopen. The rule editor is built from the API's list of fields, operators and allowed values, and the API checks every rule against the same list (a test confirms all 61 seeded scholarships pass). The form reports every problem at once, by field; links must be https.
- [x] Analytics: students, recent sign-ups and profile progress; applications by status, award rate (of those with a result) and yearly amount awarded; students by category, course level and state; most tracked scholarships.
- [x] CSV exports of students, applications and scholarships: students only by internal number (no names, emails or phones), cells starting with = + - @ saved as text, UTF-8 with a byte-order mark for Excel.
- [x] Tracked applications list with status filter; an admin status change notifies the student.
- [x] Admins land on the admin area after login and get their own menu; students who open it see that it is for the team.
- [ ] Review queue for in-app applications: not built, for the reason in phase 4 (every listed scholarship is applied for on its official portal).

### Phase 7: final pass over the frontend (done, branch `features`)

- [x] Team's visual design kept; every page checked together as a guest, a student and an admin, on a desktop and a 375px phone screen.
- [x] Every page loads from the API; no scholarship data in the frontend. The browser keeps only the login session (the old copy of the profile is gone; the top bar shows the account's name and initials). The home page search now opens Find Scholarships with what was typed.
- [x] Scholarship card shows eligible / maybe / not eligible and the deciding rule: the unmet rule for "not eligible", and for "maybe" the first rule the profile can't answer yet ("Add to your profile to check: …").
- [x] Admin pages need the ADMIN role (the API checks it on every call); anyone else sees only "Admin area" and a way back.
- [x] Accessibility: an automated check on every page (labels on every input, names on every button and link, alt text, one h1 and no skipped heading levels, no duplicate ids or positive tabindex, text contrast of 4.5:1, 3:1 for large text) finds nothing. Skip link to the main content, visible focus on every control, `aria-current` on the menu, page titles per page, reduced motion respected, a 404 page.
- [x] Images through `next/image` (sized and lazy-loaded; banners preloaded); 11 unused images removed. Lint: no errors or warnings.

### Phase 8: testing and CI (done, branch `features`)

- [x] Backend, 166 tests: new unit tests for application status history, renewals, the daily reminder job (with mocked repositories) and validation (sign-up, profile, Indian states, the admin scholarship form), next to the existing engine tests.
- [x] Integration tests against MySQL 8.4 with Testcontainers: every migration, the student flow from sign-up to renewal, Indian-script text, and MySQL's unique and check constraints (which H2 doesn't fully copy). Skipped without Docker.
- [x] Frontend, 29 Vitest tests: match wording, error messages, safe redirects, and the sign-up, login and admin scholarship forms. They found nested labels in the rule editor that made screen readers read each state as "Value Values Kerala"; fixed.
- [x] Playwright: register, profile, recommendations, track and mark applied, admin marks it awarded and the student is notified, and a student kept out of the admin area.
- [x] GitHub Actions (`.github/workflows/ci.yml`): backend build and tests (MySQL included), frontend format, lint, unit tests and build, and the Playwright tests, on every push and pull request.
- [ ] Apply and review inside ScholarMate: not tested because not built (phase 4); the browser test covers tracking an application made on the official portal and the admin's status change instead.

### Phase 9: deployment

- Frontend on Vercel.
- Backend as a Docker image on Render (free web service).
- MySQL on a managed free tier (Aiven or TiDB Cloud).
- `DEPLOY.md` with each step, environment variables and a security checklist.
- Health endpoint, startup check for missing settings.

### Phase 10: documentation and report

- Rewrite `README.md` and `backend/README.md` to describe what exists, how to run it, and how it is tested.
- Update the Major Project report for the Spring Boot + MySQL design: architecture diagram, ER diagram, API table, test results, new screenshots.

## 5. Decisions still open

- Who owns which phase. Suggested: Pooja on applications and documents (phase 4), Shristi on security and admin (phases 0, 1, 6), Aparna on data, engine and reminders (phases 2, 3, 5), Astha on frontend and testing (phases 7, 8), with everyone on the report.
- Whether the repository stays public. Student data is never committed, but a private repository avoids questions about the scholarship data and test accounts.
- Resend or college SMTP for email.

## 6. Definition of done for the submission

- A student can register, complete a profile, see which of the 61 scholarships they qualify for and why, apply or track an application, and get reminders before deadlines and renewals.
- An admin can add a scholarship with rules, review applications and see analytics.
- CI is green on `main`, and the app is live on a public URL.
- README, deployment guide and report match the code.
