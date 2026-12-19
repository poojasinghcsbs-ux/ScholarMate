"use client";

import Link from "next/link";
import { useEffect, useState } from "react";
import Portal from "../components/Portal";
import { apiRequest } from "../lib/api";
import { useSession } from "../lib/session";

const EMAIL_OPTIONS = [
  [
    "emailDeadlineReminders",
    "Deadline reminders",
    "30, 7 and 1 days before the last date of a scholarship you plan to apply for.",
  ],
  ["emailNewMatches", "New matches", "When new scholarships match your profile."],
  [
    "emailRenewalReminders",
    "Renewal reminders",
    "A month and a week before an awarded scholarship is due for renewal.",
  ],
  [
    "emailStatusUpdates",
    "Application updates",
    "When the ScholarMate team changes the status of one of your applications.",
  ],
];

export default function Settings() {
  const { ready, signedIn, user } = useSession();
  const [loaded, setLoaded] = useState({ user: null, settings: null, error: "" });
  const [draft, setDraft] = useState(null);
  const [state, setState] = useState({ busy: false, saved: false, error: "" });
  const loading = signedIn && loaded.user !== user;

  useEffect(() => {
    if (!signedIn) return;
    let active = true;
    apiRequest("/api/notifications/settings")
      .then((settings) => active && setLoaded({ user, settings, error: "" }))
      .catch((error) => active && setLoaded({ user, settings: null, error: error.message }));
    return () => {
      active = false;
    };
  }, [signedIn, user]);

  const settings = draft ?? loaded.settings;
  const dirty =
    draft !== null && EMAIL_OPTIONS.some(([key]) => draft[key] !== loaded.settings[key]);

  const toggle = (key) => {
    setDraft({ ...settings, [key]: !settings[key] });
    setState({ busy: false, saved: false, error: "" });
  };

  const save = async (event) => {
    event.preventDefault();
    setState({ busy: true, saved: false, error: "" });
    try {
      const body = Object.fromEntries(EMAIL_OPTIONS.map(([key]) => [key, settings[key]]));
      const updated = await apiRequest("/api/notifications/settings", {
        method: "PUT",
        body: JSON.stringify(body),
      });
      setLoaded({ ...loaded, settings: updated });
      setDraft(null);
      setState({ busy: false, saved: true, error: "" });
    } catch (error) {
      setState({ busy: false, saved: false, error: error.message });
    }
  };

  return (
    <Portal active="Settings">
      <div className="page">
        <h1 className="page-title">Settings</h1>
        <p className="subcopy">Your account and what we email you.</p>
        {!ready || loading ? (
          <p className="subcopy">Loading your settings…</p>
        ) : !signedIn ? (
          <section className="empty">
            <h2>Log in to manage settings</h2>
            <p>Account and email settings are kept for your account.</p>
            <Link href="/login?next=/settings" className="primary">
              Log In
            </Link>
          </section>
        ) : (
          <div className="settings-stack">
            <section className="panel">
              <h2>Account</h2>
              <dl className="account-details">
                <dt>Name</dt>
                <dd>{user.fullName}</dd>
                <dt>Email</dt>
                <dd>{user.email}</dd>
              </dl>
              <p className="field-hint">
                Change your name and details in <Link href="/profile">My Profile</Link>.
              </p>
            </section>

            <form className="panel" onSubmit={save}>
              <h2>Email notifications</h2>
              <p className="subcopy">
                Everything always appears in <Link href="/notifications">Notifications</Link>.
                Choose what we also send to {user.email}.
              </p>
              {loaded.error && (
                <p className="form-alert" role="alert">
                  {loaded.error}
                </p>
              )}
              {settings && !settings.emailAvailable && (
                <p className="notice">
                  Email isn&apos;t switched on for this ScholarMate server yet, so nothing is sent
                  for now. Your choices are saved for when it is.
                </p>
              )}
              {settings && (
                <ul className="toggle-list">
                  {EMAIL_OPTIONS.map(([key, title, hint]) => (
                    <li key={key}>
                      <label className="check-row">
                        <input
                          type="checkbox"
                          checked={settings[key]}
                          onChange={() => toggle(key)}
                        />
                        <span>
                          <b>{title}</b>
                          <small>{hint}</small>
                        </span>
                      </label>
                    </li>
                  ))}
                </ul>
              )}
              {state.error && (
                <p className="form-alert" role="alert">
                  {state.error}
                </p>
              )}
              <div className="form-actions">
                <button type="submit" className="primary" disabled={!dirty || state.busy}>
                  {state.busy ? "Saving…" : "Save"}
                </button>
                <span role="status" className="form-note">
                  {state.saved ? "Saved." : ""}
                </span>
              </div>
            </form>
          </div>
        )}
      </div>
    </Portal>
  );
}
