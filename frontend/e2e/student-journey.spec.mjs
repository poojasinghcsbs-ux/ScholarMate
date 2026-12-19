import { expect, test } from "@playwright/test";

// One student's journey, then an admin reviewing it. Runs in order and shares this state.
test.describe.configure({ mode: "serial" });

const stamp = Date.now();
const student = {
  name: `Asha E2E ${stamp}`,
  email: `asha.e2e.${stamp}@example.test`,
  password: "Journey2026",
};
let tracked = "";

/**
 * A page with the user logged in (each test gets a fresh browser context). A run logs in 7 times;
 * the API allows 30 logins per address in 15 minutes, so a reused local API needs a restart after
 * about four runs ("Too many login attempts"). CI starts a fresh API every time.
 */
async function logIn(page, email, password) {
  await page.goto("/login");
  await page.getByLabel("Email address").fill(email);
  await page.getByLabel("Password", { exact: true }).fill(password);
  await page.getByRole("button", { name: /log in/i }).click();
  // Logged in once the app has moved on from the login page.
  await page.waitForURL((url) => !url.pathname.startsWith("/login"));
}

test("register: a new student creates an account and lands on the profile", async ({ page }) => {
  await page.goto("/signup");
  await expect(page).toHaveTitle("Create an account · ScholarMate");
  await page.getByLabel("Full name").fill(student.name);
  await page.getByLabel("Email address").fill(student.email);
  await page.getByLabel("Password", { exact: true }).fill(student.password);
  await page.getByLabel("Confirm password").fill(student.password);
  await page.getByRole("button", { name: /create account/i }).click();

  await expect(page).toHaveURL(/\/profile\?welcome=1/);
  await expect(page.getByRole("heading", { level: 1 })).toBeVisible();
  await expect(page.getByText(student.name).first()).toBeVisible();
});

test("profile: the student fills in all three sections", async ({ page }) => {
  await logIn(page, student.email, student.password);
  await page.goto("/profile");

  await page.getByLabel("Gender").selectOption("FEMALE");
  await page.getByLabel("Domicile state").selectOption("Kerala");
  await page.getByRole("button", { name: "Save & Continue →" }).click();
  await expect(page.getByRole("status").filter({ hasText: "Saved" })).toBeVisible();

  await page.getByLabel("Currently studying").selectOption("UNDERGRADUATE");
  await page.getByLabel("Class 12 percentage").fill("92.5");
  await page.getByRole("button", { name: "Save & Continue →" }).click();
  await expect(page.getByRole("status").filter({ hasText: "Saved" })).toBeVisible();

  await page.getByLabel("Category").selectOption("OBC");
  await page.getByLabel("Annual family income (₹)").fill("240000");
  await page.getByRole("button", { name: "Save Profile" }).click();
  await expect(page.getByRole("status").filter({ hasText: "Profile saved." })).toBeVisible();
});

test("recommendations: matches are listed with the rule that decides each", async ({ page }) => {
  await logIn(page, student.email, student.password);
  await page.goto("/recommendations");
  await expect(page).toHaveTitle("AI Recommendations · ScholarMate");

  const qualify = page.getByRole("heading", { name: /You qualify \(\d+\)/ });
  await expect(qualify).toBeVisible();
  await expect(page.getByText(/✓ You qualify/).first()).toBeVisible();

  // Open the first scholarship the student qualifies for.
  await page
    .getByRole("link", { name: /View Details/ })
    .first()
    .click();
  await expect(page).toHaveURL(/\/scholarships\/[a-z0-9-]+$/);
  tracked = (await page.getByRole("heading", { level: 1 }).textContent()).trim();
  expect(tracked).not.toBe("");
});

test("apply: the student tracks it and marks it applied", async ({ page }) => {
  await logIn(page, student.email, student.password);
  await page.goto("/recommendations");
  await page
    .getByRole("link", { name: /View Details/ })
    .first()
    .click();
  await expect(page.getByRole("heading", { level: 1 })).toHaveText(tracked);

  await page.getByRole("button", { name: "Track in My Applications" }).click();
  await expect(page.getByRole("button", { name: "✓ In My Applications" })).toBeVisible();

  await page.goto("/applications");
  await expect(page.getByText(tracked).first()).toBeVisible();
  await page.getByLabel("Status").selectOption("APPLIED");
  await page.getByRole("button", { name: "Save", exact: true }).click();
  await expect(page.getByRole("status").filter({ hasText: "Saved." })).toBeVisible();
});

test("admin review: an admin marks it awarded and the student is told", async ({
  page,
  browser,
}) => {
  await logIn(page, "admin@example.test", process.env.E2E_ADMIN_PASSWORD);
  await expect(page).toHaveURL(/\/admin$/);
  await page.goto("/admin/applications");

  const row = page.getByRole("row").filter({ hasText: student.name });
  await expect(row).toContainText(tracked);
  await row.getByRole("combobox").selectOption("AWARDED");
  await row.getByRole("button", { name: "Save" }).click();
  await expect(page.getByText(`${student.name}'s application is now "Awarded"`)).toBeVisible();

  // The student sees the news.
  const studentPage = await (await browser.newContext()).newPage();
  await logIn(studentPage, student.email, student.password);
  await expect(
    studentPage.getByRole("link", { name: /Notifications, \d+ unread/ }).first(),
  ).toBeVisible();
  await studentPage.goto("/notifications");
  await expect(studentPage.getByText("Application update: Awarded")).toBeVisible();
});

test("access: a student cannot use the admin area", async ({ page }) => {
  await logIn(page, student.email, student.password);
  await page.goto("/admin/applications");
  await expect(page.getByRole("heading", { level: 1 })).toHaveText("Admin area");
  await expect(page.getByText("This area is for the ScholarMate team")).toBeVisible();
  await expect(page.getByRole("table")).toHaveCount(0);
});
