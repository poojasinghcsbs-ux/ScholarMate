# ScholarMate web app

Next.js 16 (App Router) frontend for ScholarMate. It talks to the Spring Boot API in `../backend`.

## Setup

```bash
cp .env.example .env.local   # NEXT_PUBLIC_API_BASE_URL, default http://localhost:8080
npm install
npm run dev                  # http://localhost:3000
```

Start the backend first; login, signup, the profile and the dashboard call it.

## Scripts

| Command          | What it does                           |
| ---------------- | -------------------------------------- |
| `npm run dev`    | Development server                     |
| `npm run build`  | Production build                       |
| `npm run lint`   | ESLint (Next.js core web vitals rules) |
| `npm run format` | Format the code with Prettier          |

## Layout

```text
app/              one folder per page (App Router)
app/components/   shared layout and cards
app/lib/          API client and helpers
public/assets/    images
```

The scholarship list in `app/lib/scholarships.js` is placeholder data. It is replaced by the API and the verified scholarship list in Phase 2 of `PLAN.md`.
