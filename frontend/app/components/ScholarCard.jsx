"use client";
import Link from "next/link";
import { getMatch, profileComplete } from "../lib/scholarships";
import { useStudent } from "./Portal";
export default function ScholarCard({ scholarship, compact = false }) {
  const { student, signedIn } = useStudent();
  const match =
    signedIn && profileComplete(student)
      ? `${getMatch(scholarship, student)}% Match`
      : "Complete profile";
  return (
    <article className={"scholar-card " + (compact ? "compact" : "")}>
      <div className="card-top">
        <img src={scholarship.logo} alt={scholarship.provider} />
        <button aria-label="Save scholarship">♡</button>
      </div>
      <h3>{scholarship.title}</h3>
      <p>{scholarship.provider}</p>
      {!compact && <p>{scholarship.description}</p>}
      <div className="chips">
        <span>{scholarship.level}</span>
        <span>{scholarship.type}</span>
      </div>
      <div className="card-meta">
        <span>₹ {scholarship.amount.replace("₹", "")}</span>
        <b className={match === "Complete profile" ? "profile-required" : ""}>{match}</b>
        <small>▣ Deadline: {scholarship.deadline}</small>
      </div>
      <Link className="primary-action" href={`/scholarships/${scholarship.id}`}>
        View Details →
      </Link>
    </article>
  );
}
