"use client";

import Link from "next/link";
import { useRouter } from "next/navigation";
import { useState } from "react";
import AuthLayout from "../components/AuthLayout";
import signupBg from "../../public/assets/signup-background.jpeg";
import { FormField, PasswordField } from "../components/FormField";
import { apiRequest } from "../lib/api";
import { describeError } from "../lib/formErrors";
import { saveSession } from "../lib/session";

// Same rules as the API (SignupRequest.java), checked here first so mistakes show at once.
const passwordRules = [
  ["8 to 100 characters", (p) => p.length >= 8 && p.length <= 100],
  ["At least one letter", (p) => /[A-Za-z]/.test(p)],
  ["At least one number", (p) => /\d/.test(p)],
];

function validate(form) {
  const errors = {};
  if (form.fullName.trim().length < 2) errors.fullName = "Enter your full name";
  if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(form.email.trim()))
    errors.email = "Enter a valid email address, like name@example.com";
  if (!passwordRules.every(([, ok]) => ok(form.password)))
    errors.password = "Choose a password that meets all three rules";
  if (form.confirmPassword !== form.password) errors.confirmPassword = "Passwords don't match";
  return errors;
}

export default function Signup() {
  const router = useRouter();
  const [form, setForm] = useState({ fullName: "", email: "", password: "", confirmPassword: "" });
  const [errors, setErrors] = useState({});
  const [message, setMessage] = useState("");
  const [loading, setLoading] = useState(false);

  const update = (event) => {
    setForm({ ...form, [event.target.name]: event.target.value });
    setErrors({ ...errors, [event.target.name]: undefined });
  };

  const submit = async (event) => {
    event.preventDefault();
    const found = validate(form);
    setErrors(found);
    setMessage("");
    if (Object.keys(found).length) return;

    setLoading(true);
    const credentials = { email: form.email.trim(), password: form.password };
    try {
      await apiRequest("/api/auth/signup", {
        method: "POST",
        body: JSON.stringify({ fullName: form.fullName.trim(), ...credentials }),
      });
      const session = await apiRequest("/api/auth/login", {
        method: "POST",
        body: JSON.stringify(credentials),
      });
      saveSession(session);
      router.replace("/profile?welcome=1");
    } catch (error) {
      const { form: formMessage, fields } = describeError(error);
      setErrors(fields);
      setMessage(formMessage);
      setLoading(false);
    }
  };

  const checklist = (
    <ul className="password-rules" aria-label="Password rules">
      {passwordRules.map(([label, ok]) => (
        <li key={label} className={ok(form.password) ? "met" : ""}>
          {ok(form.password) ? "✓" : "○"} {label}
        </li>
      ))}
    </ul>
  );

  return (
    <AuthLayout
      image={signupBg}
      title="Create an account"
      headline={
        <>
          Small steps.
          <br />
          Big opportunities.
        </>
      }
    >
      <form onSubmit={submit} noValidate>
        <h1>Create account</h1>
        <p className="subcopy">Start finding opportunities made for you.</p>
        <FormField
          label="Full name"
          name="fullName"
          autoComplete="name"
          maxLength={100}
          placeholder="As on your marksheet"
          value={form.fullName}
          onChange={update}
          error={errors.fullName}
          autoFocus
        />
        <FormField
          label="Email address"
          name="email"
          type="email"
          autoComplete="email"
          maxLength={150}
          placeholder="you@example.com"
          value={form.email}
          onChange={update}
          error={errors.email}
        />
        <PasswordField
          label="Password"
          name="password"
          autoComplete="new-password"
          maxLength={100}
          placeholder="Create a password"
          value={form.password}
          onChange={update}
          error={errors.password}
          hint={checklist}
        />
        <PasswordField
          label="Confirm password"
          name="confirmPassword"
          autoComplete="new-password"
          maxLength={100}
          placeholder="Type it again"
          value={form.confirmPassword}
          onChange={update}
          error={errors.confirmPassword}
        />
        {message && (
          <p className="form-alert" role="alert">
            {message}{" "}
            {message.includes("already exists") && <Link href="/login">Log in instead</Link>}
          </p>
        )}
        <button className="primary auth-submit" type="submit" disabled={loading}>
          {loading ? "Creating account…" : "Create Account →"}
        </button>
        <p className="form-note">
          Already have an account? <Link href="/login">Log in</Link>
        </p>
      </form>
    </AuthLayout>
  );
}
