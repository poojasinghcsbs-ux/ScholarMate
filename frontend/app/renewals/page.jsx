"use client";

import Link from "next/link";
import { useEffect, useState } from "react";
import Portal from "../components/Portal";
import { apiRequest } from "../lib/api";
import { formatDate, todayInIndia } from "../lib/labels";
import { useSession } from "../lib/session";

const DAY = 24 * 60 * 60 * 1000;

function dueText(dueOn, today) {
  const days = Math.round((new Date(dueOn) - new Date(today)) / DAY);
  if (days < 0) return { text: `Overdue since ${formatDate(dueOn)}`, tone: "late" };
  if (days <= 30) return { text: `Due around ${formatDate(dueOn)} · ${days} days`, tone: "soon" };
  return { text: `Due around ${formatDate(dueOn)}`, tone: "" };
}

function RenewalCard({ renewal, onChange }) {
  const today = todayInIndia();
  const [step, setStep] = useState(null); // null, "renewed" or "stop"
  const [renewedOn, setRenewedOn] = useState(today);
  const [state, setState] = useState({ busy: false, error: "" });
  const due = dueText(renewal.dueOn, today);

  const send = async (path, body) => {
    setState({ busy: true, error: "" });
    try {
      await apiRequest(`/api/students/me/renewals/${renewal.id}/${path}`, {
        method: "POST",
        body: body && JSON.stringify(body),
      });
      setStep(null);
      setState({ busy: false, error: "" });
      onChange();
    } catch (error) {
      setState({
        busy: false,
        error: error.validationErrors?.renewedOn || error.message,
      });
    }
  };

  return (
    <article className="panel renewal-card">
      <header>
        <div>
          <h2>
            <Link href={`/scholarships/${renewal.scholarshipSlug}`}>
              {renewal.scholarshipTitle}
            </Link>
          </h2>
          <p className="subcopy">{renewal.provider}</p>
        </div>
        <span className={`status-badge renewal-${due.tone || "due"}`}>
          {renewal.academicYear} renewal
        </span>
      </header>
      <p className={`renewal-due ${due.tone}`}>{due.text}</p>
      {renewal.renewalNotes && <p className="renewal-notes">{renewal.renewalNotes}</p>}
      <p className="field-hint">
        The date is an estimate, a year after last year&apos;s last date. Check the official portal
        for the real one.
      </p>
      {state.error && (
        <p className="form-alert" role="alert">
          {state.error}
        </p>
      )}
      {step === "renewed" ? (
        <form
          className="renewal-form"
          onSubmit={(e) => {
            e.preventDefault();
            send("renewed", { renewedOn });
          }}
        >
          <label className="field">
            Date you renewed
            <input
              type="date"
              value={renewedOn}
              max={today}
              required
              onChange={(e) => setRenewedOn(e.target.value)}
            />
          </label>
          <button type="submit" className="primary" disabled={state.busy || !renewedOn}>
            Save
          </button>
          <button type="button" className="link-button" onClick={() => setStep(null)}>
            Cancel
          </button>
        </form>
      ) : step === "stop" ? (
        <span className="confirm-row" role="group" aria-label="Confirm stop renewing">
          No more reminders for this scholarship?
          <button
            type="button"
            className="danger"
            onClick={() => send("stop")}
            disabled={state.busy}
          >
            Stop renewing
          </button>
          <button type="button" className="link-button" onClick={() => setStep(null)}>
            Keep
          </button>
        </span>
      ) : (
        <div className="application-actions">
          <button type="button" className="primary" onClick={() => setStep("renewed")}>
            I&apos;ve renewed it
          </button>
          <a
            className="secondary"
            href={renewal.applyUrl}
            target="_blank"
            rel="noopener noreferrer"
          >
            Official portal ↗
          </a>
          <button type="button" className="link-button muted" onClick={() => setStep("stop")}>
            Stop renewing
          </button>
        </div>
      )}
    </article>
  );
}

export default function Renewals() {
  const { ready, signedIn, user } = useSession();
  const [data, setData] = useState({ user: null, renewals: [], error: "" });
  const [reloads, setReloads] = useState(0);
  const loading = signedIn && data.user !== user;

  useEffect(() => {
    if (!signedIn) return;
    let active = true;
    apiRequest("/api/students/me/renewals")
      .then((renewals) => active && setData({ user, renewals, error: "" }))
      .catch((error) => active && setData({ user, renewals: [], error: error.message }));
    return () => {
      active = false;
    };
  }, [signedIn, user, reloads]);

  const due = data.renewals.filter((r) => r.status === "DUE");
  const past = data.renewals.filter((r) => r.status !== "DUE").reverse();

  return (
    <Portal active="Renewal Tracking">
      <div className="page">
        <h1 className="page-title">Renewal Tracking</h1>
        <p className="subcopy">
          Many scholarships must be renewed every year. Once one is marked Awarded in My
          Applications, its renewals show here, with reminders a month and a week before.
        </p>

        {!ready || loading ? (
          <p className="subcopy">Loading renewals…</p>
        ) : !signedIn ? (
          <section className="empty">
            <h2>Log in to track renewals</h2>
            <p>Keep every awarded scholarship running year after year.</p>
            <Link href="/login?next=/renewals" className="primary">
              Log In
            </Link>
          </section>
        ) : (
          <>
            {data.error && (
              <p className="form-alert" role="alert">
                {data.error}
              </p>
            )}
            {due.length === 0 && !data.error && (
              <section className="empty">
                <h2>No renewals due</h2>
                <p>
                  When a scholarship that must be renewed is marked Awarded in My Applications, next
                  year&apos;s renewal appears here.
                </p>
                <Link href="/applications" className="primary">
                  Go to My Applications
                </Link>
              </section>
            )}
            <div className="renewal-list">
              {due.map((r) => (
                <RenewalCard key={r.id} renewal={r} onChange={() => setReloads((n) => n + 1)} />
              ))}
            </div>
            {past.length > 0 && (
              <section className="panel renewal-history">
                <h2>Done</h2>
                <ul>
                  {past.map((r) => (
                    <li key={r.id}>
                      <b>{r.scholarshipTitle}</b> · {r.academicYear}
                      <small>
                        {r.status === "RENEWED"
                          ? `Renewed on ${formatDate(r.renewedOn)}`
                          : "Stopped renewing"}
                      </small>
                    </li>
                  ))}
                </ul>
              </section>
            )}
          </>
        )}
      </div>
    </Portal>
  );
}
