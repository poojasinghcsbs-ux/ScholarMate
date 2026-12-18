"use client";

import Link from "next/link";
import { useEffect, useState } from "react";
import Portal from "../components/Portal";
import ScholarshipCard from "../components/ScholarshipCard";
import { apiRequest } from "../lib/api";
import { useSession } from "../lib/session";

function Section({ title, note, items, showHint = false }) {
  if (!items.length) return null;
  return (
    <section className="rec-section">
      <div className="section-head">
        <div>
          <h2>
            {title} ({items.length})
          </h2>
          <p>{note}</p>
        </div>
      </div>
      <div className="scholar-grid">
        {items.map((s) => (
          <ScholarshipCard scholarship={s} key={s.id} showHint={showHint} />
        ))}
      </div>
    </section>
  );
}

export default function Recommendations() {
  const { ready, signedIn, user } = useSession();
  const [result, setResult] = useState({ user: null, data: null, error: "" });
  const loading = signedIn && result.user !== user;

  useEffect(() => {
    if (!signedIn) return;
    let active = true;
    apiRequest("/api/students/me/recommendations")
      .then((data) => active && setResult({ user, data, error: "" }))
      .catch((error) => active && setResult({ user, data: null, error: error.message }));
    return () => {
      active = false;
    };
  }, [signedIn, user]);

  const r = result.data;
  const incomplete = r && r.profileCompleted < r.profileTotal;

  return (
    <Portal active="AI Recommendations">
      <div className="page">
        <div className="heading-row">
          <div>
            <p className="crumb">PERSONALISED FOR YOU</p>
            <h1 className="page-title">Recommended for You</h1>
            <p className="subcopy">
              Every scholarship that isn&apos;t closed, checked rule by rule against your profile.
            </p>
          </div>
        </div>

        {!ready || loading ? (
          <p className="subcopy">Checking scholarships against your profile…</p>
        ) : !signedIn ? (
          <section className="empty">
            <h2>Log in to see your matches</h2>
            <p>ScholarMate checks each scholarship&apos;s rules against your profile.</p>
            <Link className="primary" href="/login?next=/recommendations">
              Log In
            </Link>
          </section>
        ) : result.error ? (
          <p className="form-alert" role="alert">
            {result.error}
          </p>
        ) : (
          <>
            {incomplete && (
              <section className="footer-banner">
                <i aria-hidden="true">✎</i>
                <span>
                  <b>
                    Your profile is {r.profileCompleted} of {r.profileTotal} complete
                  </b>
                  <small>
                    {r.maybe.length
                      ? `Fill in the rest to check ${r.maybe.length} more scholarship${r.maybe.length === 1 ? "" : "s"}.`
                      : "Fill in the rest so every rule can be checked."}
                  </small>
                </span>
                <Link className="primary" href="/profile">
                  Complete Profile →
                </Link>
              </section>
            )}
            {!r.eligible.length && (
              <section className="empty">
                <h2>No scholarships match you right now</h2>
                <p>
                  {incomplete
                    ? "Complete your profile so ScholarMate can check every rule."
                    : "New scholarships open through the year. Check back, or browse them all."}
                </p>
                <Link className="primary" href="/scholarships">
                  Browse all scholarships
                </Link>
              </section>
            )}
            <Section
              title="You qualify"
              note="Your profile meets every rule. Apply before the last date."
              items={r.eligible}
            />
            <Section
              title="Could qualify"
              note="Nothing rules you out, but your profile is missing details these need."
              items={r.maybe}
            />
            <Section
              title="Just missed"
              note="You miss one limit on marks, income or year. Worth a look if your figures change."
              items={r.almost}
              showHint
            />
          </>
        )}
      </div>
    </Portal>
  );
}
