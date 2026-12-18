"use client";

import Link from "next/link";
import { useRouter } from "next/navigation";
import { useState } from "react";
import { apiRequest } from "../lib/api";

export default function Signup() {
  const router = useRouter();
  const [message, setMessage] = useState("");
  const [loading, setLoading] = useState(false);

  const submit = async (event) => {
    event.preventDefault();
    setLoading(true);
    setMessage("");
    const form = event.currentTarget;
    try {
      await apiRequest("/api/auth/signup", {
        method: "POST",
        body: JSON.stringify({
          fullName: form.name.value,
          email: form.email.value,
          password: form.password.value,
        }),
      });
      const login = await apiRequest("/api/auth/login", {
        method: "POST",
        body: JSON.stringify({ email: form.email.value, password: form.password.value }),
      });
      localStorage.setItem("scholarMateToken", login.token);
      localStorage.setItem("scholarMateAccount", JSON.stringify(login.user));
      localStorage.setItem("scholarMateSession", JSON.stringify({ email: login.user.email }));
      localStorage.setItem(
        "scholarMateProfile",
        JSON.stringify({ fullName: login.user.fullName, email: login.user.email }),
      );
      setMessage("Account created successfully.");
      router.push("/profile");
    } catch (error) {
      setMessage(error.message);
    } finally {
      setLoading(false);
    }
  };

  return (
    <main className="auth">
      <section className="auth-art">
        <img src="/assets/signup-background.jpeg" alt="" />
        <div className="portal-brand">
          <span>🎓</span>
          <b>
            ScholarMate<small>Learn Today, Lead Tomorrow</small>
          </b>
        </div>
        <h1>
          Small steps.
          <br />
          Big opportunities.
        </h1>
      </section>
      <section className="auth-panel">
        <form className="auth-form" onSubmit={submit}>
          <Link href="/home">← Back to home</Link>
          <h1>Create account</h1>
          <p className="subcopy">Start finding opportunities made for you.</p>
          <label className="field">
            Full name
            <input required name="name" minLength="2" maxLength="100" placeholder="Your name" />
          </label>
          <label className="field">
            Email address
            <input required name="email" type="email" placeholder="you@example.com" />
          </label>
          <label className="field">
            Password
            <input
              required
              name="password"
              type="password"
              minLength="8"
              maxLength="100"
              placeholder="Create a password"
            />
          </label>
          {message && (
            <p className="form-note" role="alert">
              {message}
            </p>
          )}
          <button className="primary" type="submit" disabled={loading}>
            {loading ? "Creating account..." : "Create Account →"}
          </button>
          <p className="form-note">
            Already have an account? <Link href="/login">Log in</Link>
          </p>
        </form>
      </section>
    </main>
  );
}
