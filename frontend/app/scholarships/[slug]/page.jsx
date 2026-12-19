"use client";

import Image from "next/image";
import banner from "../../../public/assets/scholarship-details-banner.jpeg";
import Link from "next/link";
import { useParams } from "next/navigation";
import { useEffect, useState } from "react";
import Portal from "../../components/Portal";
import { apiRequest } from "../../lib/api";
import { formatDate, label, MATCH_TEXT, PROVIDER_TYPES, statusText } from "../../lib/labels";
import { useSession } from "../../lib/session";

const TABS = ["Overview", "Eligibility", "Documents", "How to Apply"];

function TrackButton({ scholarship }) {
  const { signedIn } = useSession();
  const [state, setState] = useState({ busy: false, message: "", done: false });

  if (!signedIn) {
    return (
      <Link className="secondary block" href={`/login?next=/scholarships/${scholarship.slug}`}>
        Log in to track this scholarship
      </Link>
    );
  }

  const track = async () => {
    setState({ busy: true, message: "", done: false });
    try {
      await apiRequest("/api/students/me/applications", {
        method: "POST",
        body: JSON.stringify({ scholarshipId: scholarship.id }),
      });
      setState({ busy: false, message: "Added to My Applications.", done: true });
    } catch (error) {
      setState({ busy: false, message: error.message, done: error.status === 409 });
    }
  };

  return (
    <>
      <button
        type="button"
        className="secondary block"
        onClick={track}
        disabled={state.busy || state.done}
      >
        {state.busy ? "Adding…" : state.done ? "✓ In My Applications" : "Track in My Applications"}
      </button>
      {state.message && (
        <p className="form-note" role="status">
          {state.message} {state.done && <Link href="/applications">View →</Link>}
        </p>
      )}
    </>
  );
}

export default function ScholarshipDetails() {
  const { slug } = useParams();
  const { ready, signedIn } = useSession();
  // Signed in, the details carry the student's match, so refetch when that changes.
  const key = `${slug}|${signedIn}`;
  const [result, setResult] = useState({ key: null, data: null, error: "" });
  const [tab, setTab] = useState(TABS[0]);
  const loading = !ready || result.key !== key;

  useEffect(() => {
    if (!ready) return;
    let active = true;
    apiRequest(`/api/scholarships/${encodeURIComponent(slug)}`)
      .then((data) => active && setResult({ key, data, error: "" }))
      .catch(
        (error) =>
          active &&
          setResult({
            key,
            data: null,
            error:
              error.status === 404
                ? "This scholarship doesn't exist or has been removed."
                : error.message,
          }),
      );
    return () => {
      active = false;
    };
  }, [key, slug, ready]);

  if (loading || !result.data) {
    return (
      <Portal active="Find Scholarships">
        <div className="page">
          <p className="crumb">
            <Link href="/scholarships">← Find Scholarships</Link>
          </p>
          {loading ? (
            <p className="subcopy">Loading scholarship…</p>
          ) : (
            <div className="empty" role="alert">
              <h2>Scholarship not found</h2>
              <p>{result.error}</p>
              <Link className="primary" href="/scholarships">
                Browse scholarships
              </Link>
            </div>
          )}
        </div>
      </Portal>
    );
  }

  const d = result.data;
  const s = d.summary;
  const match = s.match;

  const content = {
    Overview: (
      <>
        <h2>About this scholarship</h2>
        <p>{d.description}</p>
        <div className="highlights">
          <div>
            <i aria-hidden="true">₹</i>
            <span>
              Amount<small>{s.amountText}</small>
            </span>
          </div>
          <div>
            <i aria-hidden="true">◷</i>
            <span>
              Last date<small>{s.deadline ? formatDate(s.deadline) : "Not announced yet"}</small>
            </span>
          </div>
          <div>
            <i aria-hidden="true">▣</i>
            <span>
              Opens<small>{s.opensOn ? formatDate(s.opensOn) : "Open now or not stated"}</small>
            </span>
          </div>
          <div>
            <i aria-hidden="true">↻</i>
            <span>
              Renewal<small>{s.renewable ? "Renewable every year" : "One-time award"}</small>
            </span>
          </div>
        </div>
      </>
    ),
    Eligibility: (
      <>
        <h2>Who can apply</h2>
        {match && (
          <div className={`match-summary ${match.status.toLowerCase()}`} role="status">
            <b>{MATCH_TEXT[match.status]}</b>
            {match.status === "ELIGIBLE" && "Your profile meets every rule below."}
            {match.status === "MAYBE" && (
              <>
                Nothing rules you out so far. <Link href="/profile">Complete your profile</Link> so
                ScholarMate can check the rest.
              </>
            )}
            {match.status === "NOT_ELIGIBLE" &&
              `Your profile doesn't meet ${match.total - match.met === 1 ? "one rule" : "some rules"} below.`}
          </div>
        )}
        {match ? (
          <ul className="check-list">
            {match.checks.map((c) => (
              <li key={c.label} className={c.outcome.toLowerCase()}>
                <i aria-hidden="true">{{ MET: "✓", NOT_MET: "✗", UNKNOWN: "?" }[c.outcome]}</i>
                <span>
                  {c.label}
                  <span className="visually-hidden">
                    {
                      { MET: " (met)", NOT_MET: " (not met)", UNKNOWN: " (not in your profile)" }[
                        c.outcome
                      ]
                    }
                  </span>
                  {c.hint ? (
                    <small>{c.hint}</small>
                  ) : (
                    c.yourValue && <small>Yours: {c.yourValue}</small>
                  )}
                </span>
              </li>
            ))}
          </ul>
        ) : d.rules.length ? (
          <ul className="rule-list">
            {d.rules.map((r) => (
              <li key={r.label}>{r.label}</li>
            ))}
          </ul>
        ) : (
          <p>No conditions on your course, marks, income or background.</p>
        )}
        {s.onlyFor && (
          <p className="form-alert info">
            <b>Only for</b> {s.onlyFor}. ScholarMate can&apos;t check this from your profile, so
            confirm it yourself before applying.
          </p>
        )}
        <p className="form-note">
          {signedIn ? (
            <>
              Rules as published by the provider, checked against your{" "}
              <Link href="/profile">profile</Link>. Keep it up to date.
            </>
          ) : (
            <>
              Rules as published by the provider.{" "}
              <Link href={`/login?next=/scholarships/${s.slug}`}>Log in</Link> to check them against
              your profile.
            </>
          )}
        </p>
      </>
    ),
    Documents: (
      <>
        <h2>Documents you will need</h2>
        <ul className="rule-list">
          {d.requiredDocuments.map((doc) => (
            <li key={doc}>{doc}</li>
          ))}
        </ul>
        <p className="form-note">Keep scanned copies ready before you start the application.</p>
      </>
    ),
    "How to Apply": (
      <>
        <h2>How to apply</h2>
        <ol className="rule-list">
          <li>Check that you meet every condition under Eligibility.</li>
          <li>Keep the documents listed under Documents ready.</li>
          <li>
            Apply on the official portal:{" "}
            <a href={d.applyUrl} target="_blank" rel="noopener noreferrer">
              {new URL(d.applyUrl).hostname} ↗
            </a>
          </li>
          <li>Track it in My Applications so ScholarMate can remind you of dates.</li>
        </ol>
        {d.renewalNotes && (
          <>
            <h3>Renewal</h3>
            <p>{d.renewalNotes}</p>
          </>
        )}
      </>
    ),
  };

  return (
    <Portal active="Find Scholarships" title={s.title}>
      <div className="page">
        <p className="crumb">
          <Link href="/scholarships">← Find Scholarships</Link> › Scholarship Details
        </p>
        <section className="hero-banner">
          <Image src={banner} alt="" preload sizes="(max-width: 760px) 100vw, 80vw" />
          <div className="hero-content">
            <div className="badge-row">
              <span className={`status-badge ${s.status.toLowerCase()}`}>{statusText(s)}</span>
              {match && (
                <button
                  type="button"
                  className={`status-badge ${match.status.toLowerCase()}`}
                  onClick={() => setTab("Eligibility")}
                >
                  {MATCH_TEXT[match.status]} →
                </button>
              )}
            </div>
            <h1 className="details-title">{s.title}</h1>
            <p>
              <b>{s.provider}</b> · {label(PROVIDER_TYPES, s.providerType)}
            </p>
          </div>
        </section>
        <div className="tabbar" role="tablist" aria-label="Scholarship details">
          {TABS.map((t) => (
            <button
              key={t}
              type="button"
              role="tab"
              aria-selected={tab === t}
              className={tab === t ? "active" : ""}
              onClick={() => setTab(t)}
            >
              {t}
            </button>
          ))}
        </div>
        <div className="details-grid">
          <section className="detail-content">
            <article className="panel" role="tabpanel">
              {content[tab]}
            </article>
          </section>
          <aside className="details-side">
            <article className="panel">
              <a
                className={`primary block ${s.status === "CLOSED" ? "muted" : ""}`}
                href={d.applyUrl}
                target="_blank"
                rel="noopener noreferrer"
              >
                Apply on official portal ↗
              </a>
              <TrackButton scholarship={s} />
            </article>
            <article className="panel notice">
              <b>Checked against the official source</b>
              <p>
                Rules, amount and dates were read from the provider&apos;s own page. Dates change
                every academic year, so confirm them before applying.
              </p>
              <a href={d.sourceUrl} target="_blank" rel="noopener noreferrer">
                View official source ↗
              </a>
            </article>
          </aside>
        </div>
      </div>
    </Portal>
  );
}
