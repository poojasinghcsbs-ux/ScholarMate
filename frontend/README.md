# ScholarMate web app

Next.js 16 (App Router) frontend for ScholarMate. It talks to the Spring Boot API in `../backend`.

## Setup

```bash
cp .env.example .env.local   # NEXT_PUBLIC_API_BASE_URL, default http://localhost:8080
npm install
npm run dev                  # http://localhost:3000
```

Start the backend first; login, signup, the profile and the dashboard call it. Without MySQL, run `./mvnw spring-boot:test-run` in `../backend` for an in-memory database.

If something else already uses port 8080 on your computer, start the backend on another port and point the frontend at it:

```bash
# backend (Git Bash):  PORT=8085 ./mvnw spring-boot:test-run
# frontend .env.local: NEXT_PUBLIC_API_BASE_URL=http://localhost:8085
```

## Login session

`app/lib/session.js` keeps the login token, its expiry and the user in the browser's localStorage, and `useSession()` gives pages `{ ready, signedIn, user, token }`. Nothing else is kept in the browser: the profile is always read from the API. When the API answers 401 the session is cleared and the student is sent to `/login`, then back to the page they were on.

## Scripts

| Command            | What it does                           |
| ------------------ | -------------------------------------- |
| `npm run dev`      | Development server                     |
| `npm run build`    | Production build                       |
| `npm run lint`     | ESLint (Next.js core web vitals rules) |
| `npm run format`   | Format the code with Prettier          |
| `npm test`         | Unit and component tests (Vitest)      |
| `npm run test:e2e` | Browser tests (Playwright)             |

## Tests

`tests/unit` has Vitest tests for the helpers (match wording, error messages, safe redirects after login) and for the sign-up, login and admin scholarship forms, run in jsdom with React Testing Library. They find inputs by their labels, so a missing label fails a test.

`e2e/student-journey.spec.mjs` follows one student in a real browser: sign up, fill the profile, see recommendations, track a scholarship and mark it applied, an admin marks it awarded, and the student is notified; then it checks a student can't use the admin area. Run `npx playwright install chromium` once. `npm run test:e2e` builds the frontend and starts it on port 3100, and starts the API on port 8086 with an in-memory database. Locally it can reuse an API you started yourself on 8086, if you started it with `DEV_ADMIN_PASSWORD` equal to `E2E_ADMIN_PASSWORD`.

Install with `npm ci`. `package-lock.json` lists the native binaries for every platform (the bundler, CSS tools), which CI on Linux needs; `npm install` on top of an existing `node_modules` can drop them because of an npm bug, so if the lockfile loses `@rolldown/binding-linux-x64-gnu`, regenerate it from scratch.

## Layout

```text
app/              one folder per page (App Router)
app/components/   shared layout and cards
app/lib/          API client, login session and helpers
public/assets/    images
```

Find Scholarships, scholarship details, Recommendations and the Dashboard all load the 61 verified scholarships from the API. For a signed-in student each scholarship carries their match, worked out by the backend's eligibility engine; the pages only display it (`app/lib/labels.js` has the wording).

My Applications (`app/applications`) tracks applications made on official portals, with a document checklist and status history per application (`components/ApplicationCard.jsx`), and a second tab for the document locker (`components/DocumentLocker.jsx`). Documents open through short-lived links from the API (`lib/documents.js`).

Notifications, Deadlines, Renewal Tracking and Settings (email choices) use the Phase 5 API. The unread badge in the sidebar and top bar comes from `lib/notifications.js`, which refreshes every two minutes and whenever a page calls `notificationsChanged()`.

The admin area (`app/admin`: Overview, Manage Scholarships with the editor in `components/ScholarshipForm.jsx`, Tracked Applications) is shown to accounts with the ADMIN role; `components/AdminPage.jsx` keeps everyone else out of its content, and the API checks the role on every call.

## Accessibility

Every input has a label, every button and link a name, and every page one `h1` and its own `<title>` (set inside the page; React moves it into the head). The root layout has a "Skip to main content" link, and every control shows a focus outline. Text meets 4.5:1 contrast (3:1 for large text). Pages are checked at 375px wide: tables and tab bars scroll inside their own box rather than widening the page. Use `.visually-hidden` for text meant only for screen readers.
