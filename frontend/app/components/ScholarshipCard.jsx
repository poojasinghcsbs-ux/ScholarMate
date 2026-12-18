import Link from "next/link";
import { EDUCATION_LEVELS, label, matchLine, PROVIDER_TYPES, statusText } from "../lib/labels";

/**
 * A scholarship from the API. For a signed-in student it carries `match`; `showHint` explains
 * a single missed rule in the student's own numbers instead of naming the rule.
 */
export default function ScholarshipCard({ scholarship: s, showHint = false }) {
  const levels = s.educationLevels.length
    ? s.educationLevels.map((l) => label(EDUCATION_LEVELS, l)).join(", ")
    : "All levels";
  return (
    <article className="scholar-card">
      <div className="card-top">
        <span className="provider-type">{label(PROVIDER_TYPES, s.providerType)}</span>
        <span className={`status-badge ${s.status.toLowerCase()}`}>{statusText(s)}</span>
      </div>
      <h3>
        <Link href={`/scholarships/${s.slug}`}>{s.title}</Link>
      </h3>
      <p>{s.provider}</p>
      <p className="amount-line">{s.amountText}</p>
      {s.match && (
        <p className={`match-line ${s.match.status.toLowerCase()}`}>
          {matchLine(s.match, { showHint })}
        </p>
      )}
      <div className="chips">
        <span>{levels}</span>
        {s.categories.length > 0 && <span>{s.categories.join(" / ")}</span>}
        {s.states.length > 0 && (
          <span>{s.states.length === 1 ? s.states[0] : `${s.states.length} states`}</span>
        )}
        {s.renewable && <span>Renewable</span>}
      </div>
      {s.onlyFor && <p className="only-for">Only for {s.onlyFor}</p>}
      <Link className="primary-action" href={`/scholarships/${s.slug}`}>
        View Details →
      </Link>
    </article>
  );
}
