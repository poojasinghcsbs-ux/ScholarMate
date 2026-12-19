import { describe, expect, it } from "vitest";
import { describeError } from "../../app/lib/formErrors";
import { safeNextPath } from "../../app/lib/session";

describe("safeNextPath: where to go after login", () => {
  it("keeps pages of this app", () => {
    expect(safeNextPath("/applications")).toBe("/applications");
    expect(safeNextPath("/scholarships?q=girls")).toBe("/scholarships?q=girls");
  });

  it.each([
    "https://evil.example",
    "//evil.example",
    "/\\evil.example",
    "javascript:alert(1)",
    "",
    null,
  ])("refuses %s, which could send the student to another site", (next) => {
    expect(safeNextPath(next)).toBe("/dashboard");
  });
});

describe("describeError: turning an API error into what a form shows", () => {
  it("puts field errors next to their fields", () => {
    const error = Object.assign(new Error("Check the highlighted fields."), {
      status: 400,
      validationErrors: { email: "Email must be a valid email address" },
    });
    expect(describeError(error)).toEqual({
      form: "Check the highlighted fields.",
      fields: { email: "Email must be a valid email address" },
    });
  });

  it("adds how long to wait after too many attempts", () => {
    const error = Object.assign(new Error("Too many login attempts."), {
      status: 429,
      retryAfter: 61,
    });
    expect(describeError(error).form).toBe(
      "Too many login attempts. You can try again in 2 minutes.",
    );
  });

  it("doesn't repeat a wait time the message already gives", () => {
    const error = Object.assign(new Error("Try again in 15 minutes."), {
      status: 429,
      retryAfter: 900,
    });
    expect(describeError(error).form).toBe("Try again in 15 minutes.");
  });
});
