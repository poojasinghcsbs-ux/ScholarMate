import { render, screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { beforeEach, describe, expect, it, vi } from "vitest";
import Login from "../../app/login/page";
import Signup from "../../app/signup/page";

const router = { replace: vi.fn(), push: vi.fn() };
let search = new URLSearchParams();
vi.mock("next/navigation", () => ({
  useRouter: () => router,
  useSearchParams: () => search,
  usePathname: () => "/",
}));

/** A fetch that answers each call in turn with { status, body }. */
function answer(...responses) {
  const fetchMock = vi.fn();
  for (const { status = 200, body } of responses) {
    fetchMock.mockResolvedValueOnce(
      new Response(body === undefined ? "" : JSON.stringify(body), {
        status,
        headers: { "Content-Type": "application/json" },
      }),
    );
  }
  vi.stubGlobal("fetch", fetchMock);
  return fetchMock;
}

const session = {
  token: "t",
  expiresAt: new Date(Date.now() + 3600_000).toISOString(),
  user: { id: 1, fullName: "Priya Test", email: "priya@example.test", role: "STUDENT" },
};

beforeEach(() => {
  vi.clearAllMocks();
  vi.unstubAllGlobals();
  search = new URLSearchParams();
});

describe("Sign-up form", () => {
  it("labels every input so it can be found by name", () => {
    render(<Signup />);
    for (const name of ["Full name", "Email address", "Password", "Confirm password"]) {
      expect(screen.getByLabelText(name)).toBeInTheDocument();
    }
  });

  it("shows every mistake at once, linked to its field, without calling the API", async () => {
    const fetchMock = answer();
    render(<Signup />);
    await userEvent.type(screen.getByLabelText("Email address"), "not-an-email");
    await userEvent.type(screen.getByLabelText("Password"), "short");
    await userEvent.click(screen.getByRole("button", { name: /create account/i }));

    expect(screen.getByLabelText("Full name")).toHaveAccessibleDescription("Enter your full name");
    expect(screen.getByLabelText("Email address")).toHaveAttribute("aria-invalid", "true");
    expect(screen.getByText("Choose a password that meets all three rules")).toBeInTheDocument();
    expect(screen.getByText("Passwords don't match")).toBeInTheDocument();
    expect(fetchMock).not.toHaveBeenCalled();
  });

  it("ticks off the password rules as they are met", async () => {
    render(<Signup />);
    const rules = screen.getByRole("list", { name: "Password rules" });
    await userEvent.type(screen.getByLabelText("Password"), "abc");
    expect(rules).toHaveTextContent("✓ At least one letter");
    expect(rules).toHaveTextContent("○ At least one number");
  });

  it("signs up, logs in and opens the profile", async () => {
    const fetchMock = answer({ status: 201, body: {} }, { body: session });
    render(<Signup />);
    await userEvent.type(screen.getByLabelText("Full name"), "Priya Test");
    await userEvent.type(screen.getByLabelText("Email address"), "priya@example.test");
    await userEvent.type(screen.getByLabelText("Password"), "Secret2026");
    await userEvent.type(screen.getByLabelText("Confirm password"), "Secret2026");
    await userEvent.click(screen.getByRole("button", { name: /create account/i }));

    await waitFor(() => expect(router.replace).toHaveBeenCalledWith("/profile?welcome=1"));
    expect(JSON.parse(fetchMock.mock.calls[0][1].body)).toEqual({
      fullName: "Priya Test",
      email: "priya@example.test",
      password: "Secret2026",
    });
    expect(JSON.parse(localStorage.getItem("scholarMateSession")).token).toBe("t");
  });

  it("shows the API's message and offers login when the email is taken", async () => {
    answer({ status: 409, body: { message: "An account with this email already exists." } });
    render(<Signup />);
    await userEvent.type(screen.getByLabelText("Full name"), "Priya Test");
    await userEvent.type(screen.getByLabelText("Email address"), "priya@example.test");
    await userEvent.type(screen.getByLabelText("Password"), "Secret2026");
    await userEvent.type(screen.getByLabelText("Confirm password"), "Secret2026");
    await userEvent.click(screen.getByRole("button", { name: /create account/i }));

    expect(await screen.findByRole("alert")).toHaveTextContent("already exists");
    expect(screen.getByRole("link", { name: "Log in instead" })).toHaveAttribute("href", "/login");
  });
});

describe("Login form", () => {
  it("asks for both fields before calling the API", async () => {
    const fetchMock = answer();
    render(<Login />);
    await userEvent.click(screen.getByRole("button", { name: /log in/i }));

    expect(screen.getByLabelText("Email address")).toHaveAccessibleDescription(
      "Enter your email address",
    );
    expect(screen.getByLabelText("Password")).toHaveAccessibleDescription("Enter your password");
    expect(fetchMock).not.toHaveBeenCalled();
  });

  it("shows a wrong password and clears it", async () => {
    answer({ status: 401, body: { message: "Email or password is incorrect." } });
    render(<Login />);
    await userEvent.type(screen.getByLabelText("Email address"), "priya@example.test");
    await userEvent.type(screen.getByLabelText("Password"), "Wrong2026");
    await userEvent.click(screen.getByRole("button", { name: /log in/i }));

    expect(await screen.findByRole("alert")).toHaveTextContent("Email or password is incorrect.");
    expect(screen.getByLabelText("Password")).toHaveValue("");
  });

  it("goes back to the page the student came from, but never to another site", async () => {
    search = new URLSearchParams("next=//evil.example");
    answer({ body: session });
    render(<Login />);
    await userEvent.type(screen.getByLabelText("Email address"), "priya@example.test");
    await userEvent.type(screen.getByLabelText("Password"), "Secret2026");
    await userEvent.click(screen.getByRole("button", { name: /log in/i }));

    await waitFor(() => expect(router.replace).toHaveBeenCalledWith("/dashboard"));
  });

  it("sends admins to the admin area", async () => {
    answer({ body: { ...session, user: { ...session.user, role: "ADMIN" } } });
    render(<Login />);
    await userEvent.type(screen.getByLabelText("Email address"), "admin@example.test");
    await userEvent.type(screen.getByLabelText("Password"), "Secret2026");
    await userEvent.click(screen.getByRole("button", { name: /log in/i }));

    await waitFor(() => expect(router.replace).toHaveBeenCalledWith("/admin"));
  });

  it("can show the password", async () => {
    render(<Login />);
    const password = screen.getByLabelText("Password");
    expect(password).toHaveAttribute("type", "password");
    await userEvent.click(screen.getByRole("button", { name: "Show password" }));
    expect(password).toHaveAttribute("type", "text");
  });
});
