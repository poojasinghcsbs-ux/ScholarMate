"use client";

import Link from "next/link";
import { useRouter, useSearchParams } from "next/navigation";
import { Suspense, useEffect, useState } from "react";
import AuthLayout from "../components/AuthLayout";
import studyBg from "../../public/assets/study-bg.jpeg";
import { FormField, PasswordField } from "../components/FormField";
import { apiRequest } from "../lib/api";
import { describeError } from "../lib/formErrors";
import { safeNextPath, saveSession, useSession } from "../lib/session";

function LoginForm() {
  const router = useRouter();
  const params = useSearchParams();
  const next = safeNextPath(params.get("next"));
  // Admins start in the admin area unless the link asked for a page.
  const askedFor = params.get("next");
  const startFor = (user) => (user?.role === "ADMIN" && !askedFor ? "/admin" : next);
  const { signedIn, user } = useSession();
  const home = user?.role === "ADMIN" && !askedFor ? "/admin" : next;
  const [form, setForm] = useState({ email: "", password: "" });
  const [errors, setErrors] = useState({});
  const [message, setMessage] = useState("");
  const [loading, setLoading] = useState(false);

  // Already logged in (e.g. opened /login in a second tab): go straight on.
  useEffect(() => {
    if (signedIn && !loading) router.replace(home);
  }, [signedIn, loading, home, router]);

  const update = (event) => {
    setForm({ ...form, [event.target.name]: event.target.value });
    setErrors({ ...errors, [event.target.name]: undefined });
  };

  const submit = async (event) => {
    event.preventDefault();
    const found = {};
    if (!form.email.trim()) found.email = "Enter your email address";
    if (!form.password) found.password = "Enter your password";
    setErrors(found);
    setMessage("");
    if (Object.keys(found).length) return;

    setLoading(true);
    try {
      const session = await apiRequest("/api/auth/login", {
        method: "POST",
        body: JSON.stringify({ email: form.email.trim(), password: form.password }),
      });
      saveSession(session);
      router.replace(startFor(session.user));
    } catch (error) {
      const { form: formMessage, fields } = describeError(error);
      setErrors(fields);
      setMessage(formMessage);
      setForm((f) => ({ ...f, password: "" }));
      setLoading(false);
    }
  };

  return (
    <form onSubmit={submit} noValidate>
      <h1>Welcome back</h1>
      <p className="subcopy">Log in to continue your scholarship journey.</p>
      {params.get("expired") && !message && (
        <p className="form-alert info" role="status">
          Your session has ended. Please log in again.
        </p>
      )}
      <FormField
        label="Email address"
        name="email"
        type="email"
        autoComplete="email"
        placeholder="you@example.com"
        value={form.email}
        onChange={update}
        error={errors.email}
        autoFocus
      />
      <PasswordField
        label="Password"
        name="password"
        autoComplete="current-password"
        placeholder="Enter your password"
        value={form.password}
        onChange={update}
        error={errors.password}
      />
      {message && (
        <p className="form-alert" role="alert">
          {message}
        </p>
      )}
      <button className="primary auth-submit" type="submit" disabled={loading}>
        {loading ? "Logging in…" : "Log In →"}
      </button>
      <p className="form-note">
        New to ScholarMate? <Link href="/signup">Create an account</Link>
      </p>
    </form>
  );
}

export default function Login() {
  return (
    <AuthLayout image={studyBg} title="Log in" headline="Every dream deserves a direction.">
      {/* useSearchParams needs a Suspense boundary for static rendering. */}
      <Suspense fallback={null}>
        <LoginForm />
      </Suspense>
    </AuthLayout>
  );
}
