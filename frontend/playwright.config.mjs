import { defineConfig, devices } from "@playwright/test";
import { randomBytes } from "node:crypto";
import path from "node:path";

// Browser tests (e2e/) against the real app: the backend on an in-memory database (h2 profile)
// and a production build of the frontend, on their own ports so a dev run can stay open.
const API_PORT = 8086;
const WEB_PORT = 3100;
const CI = Boolean(process.env.CI);

// The admin account the backend creates at start-up. Made up for each run unless given;
// the tests read it from here (workers inherit this process's environment).
process.env.E2E_ADMIN_PASSWORD ||= `E2e-${randomBytes(9).toString("base64url")}`;

const backend = path.resolve(import.meta.dirname, "../backend");
const mvnw = process.platform === "win32" ? `"${path.join(backend, "mvnw.cmd")}"` : "./mvnw";

export default defineConfig({
  testDir: "./e2e",
  // One story, step by step: the steps share a student and run in order.
  fullyParallel: false,
  workers: 1,
  retries: CI ? 1 : 0,
  forbidOnly: CI,
  reporter: CI ? [["list"], ["html", { open: "never" }]] : "list",
  use: {
    baseURL: `http://localhost:${WEB_PORT}`,
    trace: "retain-on-failure",
    screenshot: "only-on-failure",
  },
  projects: [{ name: "chromium", use: { ...devices["Desktop Chrome"] } }],
  webServer: [
    {
      name: "API",
      command: `${mvnw} -q -B spring-boot:test-run`,
      cwd: backend,
      url: `http://localhost:${API_PORT}/api/scholarships`,
      timeout: 240_000,
      // Locally an API you started yourself on this port is used instead (it must have been
      // started with DEV_ADMIN_PASSWORD set to E2E_ADMIN_PASSWORD). CI always starts its own.
      reuseExistingServer: !CI,
      // A server's env replaces the inherited one, so keep PATH, JAVA_HOME and the rest.
      env: {
        ...process.env,
        PORT: String(API_PORT),
        DEV_ADMIN_PASSWORD: process.env.E2E_ADMIN_PASSWORD,
        CORS_ALLOWED_ORIGINS: `http://localhost:${WEB_PORT}`,
      },
    },
    {
      name: "Web",
      command: `npx next build && npx next start -p ${WEB_PORT}`,
      url: `http://localhost:${WEB_PORT}/home`,
      timeout: 300_000,
      reuseExistingServer: false,
      env: { ...process.env, NEXT_PUBLIC_API_BASE_URL: `http://localhost:${API_PORT}` },
    },
  ],
});
