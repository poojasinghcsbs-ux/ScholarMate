"use client";

import Portal, { useStudent } from "../components/Portal";
import Link from "next/link";
import { useEffect, useState } from "react";
import { apiRequest } from "../lib/api";
import { profileComplete } from "../lib/scholarships";

export default function Dashboard() {
  const { ready, student, signedIn } = useStudent();
  const [dashboard, setDashboard] = useState(null);
  const [error, setError] = useState("");
  const [loading, setLoading] = useState(true);
  const complete = profileComplete(student);

  useEffect(() => {
    if (!signedIn) {
      setLoading(false);
      return;
    }
    apiRequest("/api/students/me/dashboard")
      .then(setDashboard)
      .catch((fetchError) => setError(fetchError.message))
      .finally(() => setLoading(false));
  }, [signedIn]);

  return (
    <Portal active="Dashboard">
      <div className="page">
        <section className="hero-banner">
          <img src="/assets/dashboard-banner.jpeg" alt="Keep going" />
          <div className="hero-content">
            <h1>
              {signedIn
                ? `Good Evening, ${student.fullName || "Student"}!`
                : "Welcome to ScholarMate"}
            </h1>
            <p>
              {signedIn
                ? "Here’s your scholarship journey at a glance."
                : "Create an account and profile to receive personalised scholarships."}
            </p>
          </div>
        </section>
        {!signedIn ? (
          <section className="empty">
            <h2>Start your scholarship journey</h2>
            <p>
              Log in or create an account to view applications, deadline reminders and your
              recommendations.
            </p>
            <Link className="primary" href="/login">
              Log In
            </Link>
          </section>
        ) : (
          <>
            {loading ? (
              <p className="subcopy">Loading dashboard...</p>
            ) : error ? (
              <p className="form-note" role="alert">
                {error}
              </p>
            ) : (
              <>
                <div className="stats-grid">
                  <article className="panel stat-card">
                    <b>{dashboard?.totalApplications || 0}</b>
                    <span>Applied</span>
                  </article>
                  <article className="panel stat-card">
                    <b>{dashboard?.pendingApplications || 0}</b>
                    <span>Under Review</span>
                  </article>
                  <article className="panel stat-card">
                    <b>{dashboard?.approvedApplications || 0}</b>
                    <span>Shortlisted</span>
                  </article>
                  <article className="panel stat-card">
                    <b>{dashboard?.upcomingDeadlines?.length || 0}</b>
                    <span>Upcoming Deadlines</span>
                  </article>
                </div>
                <div className="dashboard-grid">
                  <section>
                    <div className="section-head">
                      <h2>Upcoming Application Deadlines</h2>
                      <Link href="/applications">View All →</Link>
                    </div>
                    {dashboard?.upcomingDeadlines?.length ? (
                      <div>
                        {dashboard.upcomingDeadlines.map((deadline) => (
                          <article
                            className="panel list-line"
                            key={`${deadline.scholarshipId}-${deadline.deadline}`}
                          >
                            <i>▣</i>
                            <span>
                              <b>{deadline.scholarshipTitle}</b>
                              <br />
                              Deadline: {deadline.deadline} · {deadline.status}
                            </span>
                          </article>
                        ))}
                      </div>
                    ) : (
                      <div className="empty">No upcoming deadlines.</div>
                    )}
                  </section>
                  <aside className="right-stack">
                    <article className="panel">
                      <h2>Your Progress</h2>
                      <div className="progress-bar">
                        <span style={{ width: complete ? "100%" : "35%" }} />
                      </div>
                      <p className="subcopy">
                        {complete
                          ? "Your profile is ready for eligibility checks."
                          : "Complete your profile to improve recommendations."}
                      </p>
                      <Link href="/profile" className="primary">
                        {complete ? "View Profile" : "Complete Profile"} →
                      </Link>
                    </article>
                  </aside>
                </div>
              </>
            )}
          </>
        )}
      </div>
    </Portal>
  );
}
