"use client";
import Portal, { useStudent } from "../components/Portal";
import ScholarCard from "../components/ScholarCard";
import { scholarships, profileComplete } from "../lib/scholarships";
import Link from "next/link";
export default function Recommendations() {
  const { signedIn, student } = useStudent();
  const ready = signedIn && profileComplete(student);
  return (
    <Portal active="AI Recommendations">
      <div className="page">
        <div className="heading-row">
          <div>
            <p className="crumb">PERSONALISED FOR YOU</p>
            <h1 className="page-title">AI Recommendations</h1>
            <p className="subcopy">
              ScholarMate compares your profile with scholarship criteria to find relevant
              opportunities.
            </p>
          </div>
        </div>
        {!ready ? (
          <section className="empty">
            <h2>Complete your profile for AI recommendations</h2>
            <p>
              Academic and eligibility details are required before we calculate personalised
              scholarship matches.
            </p>
            <Link href="/profile" className="primary">
              Complete Profile →
            </Link>
          </section>
        ) : (
          <>
            <section className="footer-banner">
              <i>✨</i>
              <span>
                <b>Your personalised matches are ready</b>
                <small>Based on your academic details and preferences.</small>
              </span>
            </section>
            <div className="scholar-grid">
              {scholarships.slice(0, 3).map((s) => (
                <ScholarCard scholarship={s} key={s.id} />
              ))}
            </div>
          </>
        )}
      </div>
    </Portal>
  );
}
