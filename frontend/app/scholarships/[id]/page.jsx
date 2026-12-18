"use client";

import { useParams } from "next/navigation";
import Portal, { useStudent } from "../../components/Portal";
import { useEffect, useState } from "react";
import Link from "next/link";
import { apiRequest } from "../../lib/api";

export default function Details() {
  const { id } = useParams();
  const { signedIn, student } = useStudent();
  const [scholarship, setScholarship] = useState(null);
  const [tab, setTab] = useState("Overview");
  const [loading, setLoading] = useState(true);
  const [message, setMessage] = useState("");
  const [applying, setApplying] = useState(false);

  useEffect(() => {
    apiRequest(`/api/scholarships/${id}`)
      .then(setScholarship)
      .catch((error) => setMessage(error.message))
      .finally(() => setLoading(false));
  }, [id]);

  const apply = async () => {
    if (!signedIn) {
      setMessage("Please log in before applying.");
      return;
    }
    setApplying(true);
    setMessage("");
    try {
      await apiRequest("/api/students/me/applications", {
        method: "POST",
        body: JSON.stringify({ scholarshipId: Number(id), notes: "" }),
      });
      setMessage("Application submitted successfully.");
    } catch (error) {
      setMessage(error.message);
    } finally {
      setApplying(false);
    }
  };

  if (loading)
    return (
      <Portal active="Find Scholarships">
        <div className="page">
          <p className="subcopy">Loading scholarship details...</p>
        </div>
      </Portal>
    );
  if (!scholarship)
    return (
      <Portal active="Find Scholarships">
        <div className="page">
          <p className="form-note" role="alert">
            {message || "Scholarship not found."}
          </p>
        </div>
      </Portal>
    );

  const content = {
    Overview: (
      <>
        <h2>About the Scholarship</h2>
        <p>
          {scholarship.description ||
            "Review the information below and complete your profile to check your eligibility."}
        </p>
      </>
    ),
    Eligibility: (
      <>
        <h2>Eligibility Criteria</h2>
        <p>
          {scholarship.eligibilityCriteria || "Eligibility criteria are listed by the provider."}
        </p>
      </>
    ),
    Benefits: (
      <>
        <h2>Scholarship Benefits</h2>
        <p>
          {scholarship.amount
            ? `Financial support: ₹${Number(scholarship.amount).toLocaleString("en-IN")}`
            : "Amount not specified."}
        </p>
      </>
    ),
    Documents: (
      <>
        <h2>Documents Required</h2>
        <p>
          Prepare your marksheet, photo ID, income certificate where applicable and bank details.
        </p>
      </>
    ),
    "Application Process": (
      <>
        <h2>Application Process</h2>
        <ol>
          <li>Complete your profile</li>
          <li>Check eligibility</li>
          <li>Prepare documents</li>
          <li>Submit this application</li>
        </ol>
      </>
    ),
    "Important Dates": (
      <>
        <h2>Important Dates</h2>
        <p>
          Application deadline: <b>{scholarship.deadline || "Not specified"}</b>
        </p>
      </>
    ),
  };

  return (
    <Portal active="Find Scholarships">
      <div className="page">
        <p className="crumb">
          <Link href="/scholarships">← Find Scholarships</Link> › Scholarship Details
        </p>
        <section className="hero-banner">
          <img src="/assets/scholarship-details-banner.jpeg" alt="For a greater tomorrow" />
          <div className="hero-content">
            <h1>{scholarship.title}</h1>
            <p>
              <b>{scholarship.provider}</b>
            </p>
            <p>{scholarship.description}</p>
          </div>
        </section>
        <div className="tabbar">
          {Object.keys(content).map((t) => (
            <button key={t} className={tab === t ? "active" : ""} onClick={() => setTab(t)}>
              {t}
            </button>
          ))}
        </div>
        <div className="details-grid">
          <section className="detail-content">
            <article className="panel">{content[tab]}</article>
          </section>
          <aside className="details-side">
            <article className="panel">
              <button className="primary" onClick={apply} disabled={applying}>
                {applying ? "Submitting..." : "Apply Now →"}
              </button>
              <button
                className="primary"
                style={{ background: "#fff", color: "#801827", border: "1px solid #801827" }}
                onClick={() =>
                  setMessage(
                    signedIn ? "Scholarship saved." : "Please log in to save scholarships.",
                  )
                }
              >
                ♡ Save Scholarship
              </button>
              {message && (
                <p className="form-note" role="status">
                  {message}
                </p>
              )}
            </article>
            <article className="panel notice">
              <b>Profile eligibility</b>
              <p>
                {student.fullName
                  ? "Your profile is used to evaluate application eligibility."
                  : "Complete your profile before applying."}
              </p>
              {signedIn && <Link href="/profile">Complete Profile →</Link>}
            </article>
          </aside>
        </div>
      </div>
    </Portal>
  );
}
