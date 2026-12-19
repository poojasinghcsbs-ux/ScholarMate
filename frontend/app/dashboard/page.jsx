"use client";

import Image from "next/image";
import banner from "../../public/assets/dashboard-banner.jpeg";
import Link from "next/link";
import { useEffect, useState } from "react";
import Portal from "../components/Portal";
import ScholarshipCard from "../components/ScholarshipCard";
import { apiRequest } from "../lib/api";
import { formatDate } from "../lib/labels";
import { useSession } from "../lib/session";

const CLOSING_SOON_DAYS = 30;

function greeting() {
  const hour = new Date().getHours();
  return hour < 12 ? "Good Morning" : hour < 17 ? "Good Afternoon" : "Good Evening";
}

export default function Dashboard() {
  const { ready, signedIn, user } = useSession();
  const [result, setResult] = useState({ user: null, dashboard: null, recs: null, error: "" });
  const loading = signedIn && result.user !== user;

  useEffect(() => {
    if (!signedIn) return;
    let active = true;
    Promise.all([
      apiRequest("/api/students/me/dashboard"),
      apiRequest("/api/students/me/recommendations"),
    ])
      .then(([dashboard, recs]) => active && setResult({ user, dashboard, recs, error: "" }))
      .catch(
        (error) => active && setResult({ user, dashboard: null, recs: null, error: error.message }),
      );
    return () => {
      active = false;
    };
  }, [signedIn, user]);

  const { dashboard, recs } = result;
  const closingSoon = recs
    ? recs.eligible.filter((s) => s.status === "OPEN" && s.daysLeft <= CLOSING_SOON_DAYS)
    : [];
  const complete = recs && recs.profileCompleted === recs.profileTotal;
  const percent = recs ? Math.round((100 * recs.profileCompleted) / recs.profileTotal) : 0;

  return (
    <Portal active="Dashboard">
      <div className="page">
        <section className="hero-banner">
          <Image src={banner} alt="" preload sizes="(max-width: 760px) 100vw, 80vw" />
          <div className="hero-content">
            <h1>
              {signedIn
                ? `${greeting()}, ${user.fullName.split(" ")[0]}!`
                : "Welcome to ScholarMate"}
            </h1>
            <p>
              {signedIn
                ? "Here’s your scholarship journey at a glance."
                : "Create an account and profile to receive personalised scholarships."}
            </p>
          </div>
        </section>

        {!ready ? null : !signedIn ? (
          <section className="empty">
            <h2>Start your scholarship journey</h2>
            <p>
              Log in or create an account to see the scholarships you qualify for and track their
              deadlines.
            </p>
            <Link className="primary" href="/login">
              Log In
            </Link>
          </section>
        ) : loading ? (
          <p className="subcopy">Loading your dashboard…</p>
        ) : result.error ? (
          <p className="form-alert" role="alert">
            {result.error}
          </p>
        ) : (
          <>
            <div className="stats-grid">
              <Link className="panel stat-card" href="/recommendations">
                <b>{recs.eligible.length}</b>
                <span>
                  Scholarships you qualify for<small>open or opening soon</small>
                </span>
              </Link>
              <Link className="panel stat-card" href="/recommendations">
                <b>{closingSoon.length}</b>
                <span>
                  Closing in {CLOSING_SOON_DAYS} days<small>among those you qualify for</small>
                </span>
              </Link>
              <Link className="panel stat-card" href="/applications">
                <b>{dashboard.totalApplications}</b>
                <span>
                  Tracked<small>{dashboard.appliedApplications} applied</small>
                </span>
              </Link>
              <Link className="panel stat-card" href="/profile">
                <b>
                  {recs.profileCompleted}/{recs.profileTotal}
                </b>
                <span>
                  Profile details<small>{complete ? "complete" : "filled in"}</small>
                </span>
              </Link>
            </div>
            <div className="dashboard-grid">
              <section>
                <div className="section-head">
                  <h2>Best matches closing soon</h2>
                  <Link href="/recommendations">View All →</Link>
                </div>
                {closingSoon.length ? (
                  <div className="scholar-grid">
                    {closingSoon.slice(0, 3).map((s) => (
                      <ScholarshipCard scholarship={s} key={s.id} />
                    ))}
                  </div>
                ) : (
                  <div className="empty">
                    {recs.eligible.length
                      ? `None of your matches close in the next ${CLOSING_SOON_DAYS} days.`
                      : complete
                        ? "No open scholarship matches your profile right now."
                        : "Complete your profile to find scholarships you qualify for."}
                  </div>
                )}
                <div className="section-head">
                  <h2>Still to apply</h2>
                  <Link href="/applications">View All →</Link>
                </div>
                {dashboard.upcomingDeadlines.length ? (
                  <div>
                    {dashboard.upcomingDeadlines.map((d) => (
                      <article className="panel list-line" key={d.applicationId}>
                        <i aria-hidden="true">▣</i>
                        <span>
                          <b>{d.scholarshipTitle}</b>
                          <br />
                          Last date {formatDate(d.deadline)}
                        </span>
                      </article>
                    ))}
                  </div>
                ) : (
                  <div className="empty">
                    Scholarships you plan to apply for show their last dates here.
                  </div>
                )}
              </section>
              <aside className="right-stack">
                <article className="panel">
                  <h2>Your Profile</h2>
                  <div
                    className="progress-bar"
                    role="progressbar"
                    aria-valuenow={percent}
                    aria-valuemin={0}
                    aria-valuemax={100}
                    aria-label="Profile complete"
                  >
                    <span style={{ width: `${percent}%` }} />
                  </div>
                  <p className="subcopy">
                    {complete
                      ? "Every scholarship rule can be checked against your profile."
                      : `${recs.profileTotal - recs.profileCompleted} details missing. ${
                          recs.maybe.length
                            ? `Add them to check ${recs.maybe.length} more scholarship${recs.maybe.length === 1 ? "" : "s"}.`
                            : "Add them so every rule can be checked."
                        }`}
                  </p>
                  <Link href="/profile" className="primary">
                    {complete ? "View Profile" : "Complete Profile"} →
                  </Link>
                </article>
                {recs.almost.length > 0 && (
                  <article className="panel">
                    <h2>Just missed</h2>
                    <p className="subcopy">
                      You miss one limit on marks, income or year of study for {recs.almost.length}{" "}
                      scholarship{recs.almost.length === 1 ? "" : "s"}.
                    </p>
                    <Link href="/recommendations" className="secondary">
                      See which →
                    </Link>
                  </article>
                )}
              </aside>
            </div>
          </>
        )}
      </div>
    </Portal>
  );
}
