import react from "@vitejs/plugin-react";
import { defineConfig } from "vitest/config";

// Unit and component tests (tests/unit). The browser tests in e2e/ run with Playwright instead.
export default defineConfig({
  plugins: [react()],
  test: {
    environment: "jsdom",
    include: ["tests/unit/**/*.test.{js,jsx}"],
    setupFiles: ["tests/setup.jsx"],
  },
});
