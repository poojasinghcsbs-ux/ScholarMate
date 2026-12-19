"use client";

import Link from "next/link";
import { useEffect, useState } from "react";
import Portal from "../components/Portal";
import { apiRequest } from "../lib/api";
import { formatDate, todayInIndia } from "../lib/labels";
import { useSession } from "../lib/session";

const DAY = 24 * 60 * 60 * 1000;
const SOON_DAYS = 45;

const daysUntil = (date, today) => Math.round((new Date(date) - new Date(today)) / DAY);

function when(days) {
  if (days < 0) return `${-days} days overdue`;
  if (days === 0) return "Today";
  if (days === 1) return "Tomorrow";
  return `${days} days left`;
}

/** Everything with a date, soonest first: applications to make, renewals, and new matches. */
function buildItems({ applications, renewals, recommendations }, today) {
  const tracked = new Set(applications.map((a) => a.scholarship.id));
  const items = [
    ...applications
      .filter((a) => a.status === "PLANNED" && a.scholarship.deadline >= today)
      .map((a) => ({
        key: `a${a.id}`,
        date: a.scholarship.deadline,
        kind: "Apply",
        title: a.scholarship.title,
        note: "You planned to apply",
        href: "/applications",
      })),
    ...renewals
      .filter((r) => r.status === "DUE")
      .map((r) => ({
        key: `r${r.id}`,
        date: r.dueOn,
        kind: "Renew",
        title: r.scholarshipTitle,
        note: `${r.academicYear} renewal (estimated date)`,
        href: "/renewals",
      })),
    ...(recommendations?.eligible || [])
      .filter((s) => !tracked.has(s.id) && s.deadline && s.deadline >= today)
      .filter((s) => daysUntil(s.deadline, today) <= SOON_DAYS)
      .map((s) => ({
        key: `s${s.id}`,
        date: s.deadline,
        kind: "Matches you",
        title: s.title,
        note: "You qualify and haven't tracked it yet",
        href: `/scholarships/${s.slug}`,
      })),
  ];
  return items.sort((x, y) => x.date.localeCompare(y.date));
}

export default function Deadlines() {
  const { ready, signedIn, user } = useSession();
  const [data, setData] = useState({ user: null, items: [], error: "" });
  const loading = signedIn && data.user !== user;

  useEffect(() => {
    if (!signedIn) return;
    let active = true;
    Promise.all([
      apiRequest("/api/students/me/applications"),
      apiRequest("/api/students/me/renewals"),
      apiRequest("/api/students/me/recommendations").catch(() => null),
    ])
      .then(
        ([applications, renewals, recommendations]) =>
          active &&
          setData({
            user,
            items: buildItems({ applications, renewals, recommendations }, todayInIndia()),
            error: "",
          }),
      )
      .catch((error) => active && setData({ user, items: [], error: error.message }));
    return () => {
      active = false;
    };
  }, [signedIn, user]);

  const today = todayInIndia();

  return (
    <Portal active="Deadlines">
      <div className="page">
        <h1 className="page-title">Upcoming Deadlines</h1>
        <p className="subcopy">
          Last dates for scholarships you plan to apply for, renewals that are due, and matches
          closing within {SOON_DAYS} days, soonest first.
        </p>

        {!ready || loading ? (
          <p className="subcopy">Loading your deadlines…</p>
        ) : !signedIn ? (
          <section className="empty">
            <h2>Log in to see your deadlines</h2>
            <p>We show the dates that matter for the scholarships you track.</p>
            <Link className="primary" href="/login?next=/deadlines">
              Log In
            </Link>
          </section>
        ) : data.error ? (
          <p className="form-alert" role="alert">
            {data.error}
          </p>
        ) : data.items.length === 0 ? (
          <section className="empty">
            <h2>No deadlines coming up</h2>
            <p>Track scholarships in My Applications and their last dates will show here.</p>
            <Link className="primary" href="/recommendations">
              Find scholarships for you
            </Link>
          </section>
        ) : (
          <ol className="deadline-list">
            {data.items.map((item) => {
              const days = daysUntil(item.date, today);
              return (
                <li key={item.key} className={days <= 7 ? "urgent" : ""}>
                  <time dateTime={item.date}>
                    <b>{when(days)}</b>
                    <small>{formatDate(item.date)}</small>
                  </time>
                  <span>
                    <em>{item.kind}</em>
                    <Link href={item.href}>{item.title}</Link>
                    <small>{item.note}</small>
                  </span>
                </li>
              );
            })}
          </ol>
        )}
      </div>
    </Portal>
  );
}
