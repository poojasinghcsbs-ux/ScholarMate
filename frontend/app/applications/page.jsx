"use client";

import Portal, { useStudent } from "../components/Portal";
import Link from "next/link";
import { useEffect, useState } from "react";
import { apiRequest } from "../lib/api";

export default function Applications() {
  const { signedIn } = useStudent();
  const [applications, setApplications] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");

  useEffect(() => {
    if (!signedIn) {
      setLoading(false);
      return;
    }
    apiRequest("/api/students/me/applications")
      .then(setApplications)
      .catch((fetchError) => setError(fetchError.message))
      .finally(() => setLoading(false));
  }, [signedIn]);

  return (
    <Portal active="My Applications">
      <div className="page">
        <div className="heading-row">
          <div>
            <h1 className="page-title">My Applications</h1>
            <p className="subcopy">Track every scholarship application in one place.</p>
          </div>
          <Link href="/scholarships" className="primary">
            Find Scholarships →
          </Link>
        </div>
        {!signedIn ? (
          <section className="empty">
            <h2>Log in to see your applications</h2>
            <p>Your applications and their status appear here only after you apply.</p>
            <Link className="primary" href="/login">
              Log In
            </Link>
          </section>
        ) : loading ? (
          <p className="subcopy">Loading applications...</p>
        ) : error ? (
          <p className="form-note" role="alert">
            {error}
          </p>
        ) : applications.length ? (
          <div>
            {applications.map((application) => (
              <article className="panel list-line" key={application.id}>
                <i>▣</i>
                <span>
                  <b>{application.scholarshipTitle}</b>
                  <br />
                  <small>
                    {application.provider} · Deadline: {application.deadline || "Not specified"} ·
                    Status: {application.status}
                  </small>
                </span>
              </article>
            ))}
          </div>
        ) : (
          <section className="empty">
            <h2>No applications yet</h2>
            <p>Explore scholarships and start an application to track it here.</p>
            <Link className="primary" href="/scholarships">
              Explore Scholarships
            </Link>
          </section>
        )}
      </div>
    </Portal>
  );
}
