"use client";

import Link from "next/link";
import { useRouter } from "next/navigation";
import { useState } from "react";
import { apiRequest } from "../lib/api";

export default function Login() {
  const router = useRouter();
  const [message, setMessage] = useState("");
  const [loading, setLoading] = useState(false);

  const submit = async (event) => {
    event.preventDefault();
    setLoading(true);
    setMessage("");
    const form = event.currentTarget;
    try {
      const data = await apiRequest("/api/auth/login", {
        method: "POST",
        body: JSON.stringify({ email: form.email.value, password: form.password.value }),
      });
      localStorage.setItem("scholarMateToken", data.token);
      localStorage.setItem("scholarMateAccount", JSON.stringify(data.user));
      localStorage.setItem("scholarMateSession", JSON.stringify({ email: data.user.email }));
      localStorage.setItem(
        "scholarMateProfile",
        JSON.stringify({ fullName: data.user.fullName, email: data.user.email }),
      );
      router.push("/dashboard");
    } catch (error) {
      setMessage(error.message);
    } finally {
      setLoading(false);
    }
  };

  return (
    <main className="auth">
      <section className="auth-art">
        <img src="/assets/study-bg.jpeg" alt="" />
        <div className="portal-brand">
          <span>🎓</span>
          <b>
            ScholarMate<small>Learn Today, Lead Tomorrow</small>
          </b>
        </div>
        <h1>Every dream deserves a direction.</h1>
      </section>
      <section className="auth-panel">
        <form className="auth-form" onSubmit={submit}>
          <Link href="/home">← Back to home</Link>
          <h1>Welcome back</h1>
          <p className="subcopy">Log in to continue your scholarship journey.</p>
          <label className="field">
            Email address
            <input required name="email" type="email" placeholder="you@example.com" />
          </label>
          <label className="field">
            Password
            <input required name="password" type="password" placeholder="Enter your password" />
          </label>
          {message && (
            <p className="form-note" role="alert">
              {message}
            </p>
          )}
          <button className="primary" type="submit" disabled={loading}>
            {loading ? "Logging in..." : "Log In →"}
          </button>
          <p className="form-note">
            New to ScholarMate? <Link href="/signup">Create an account</Link>
          </p>
        </form>
      </section>
    </main>
  );
}
