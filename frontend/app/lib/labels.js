// Display text for the codes the API uses.

export const EDUCATION_LEVELS = [
  ["CLASS_11_12", "Class 11-12"],
  ["DIPLOMA", "Diploma"],
  ["UNDERGRADUATE", "Undergraduate"],
  ["POSTGRADUATE", "Postgraduate"],
  ["DOCTORATE", "PhD"],
];

export const CATEGORIES = [
  ["GENERAL", "General"],
  ["EWS", "EWS"],
  ["OBC", "OBC"],
  ["SC", "SC"],
  ["ST", "ST"],
];

export const PROVIDER_TYPES = [
  ["CENTRAL_GOVT", "Central Government"],
  ["STATE_GOVT", "State Government"],
  ["PRIVATE", "Trusts and companies"],
];

export const SORTS = [
  ["DEADLINE", "Closing soonest"],
  ["AMOUNT", "Highest amount"],
  ["TITLE", "Name (A-Z)"],
];

export const label = (pairs, code) => pairs.find(([value]) => value === code)?.[1] ?? code;

const dateFormat = new Intl.DateTimeFormat("en-IN", {
  day: "numeric",
  month: "short",
  year: "numeric",
  timeZone: "UTC",
});

/** "2026-12-31" → "31 Dec 2026". The API sends plain dates, so format them as UTC. */
export function formatDate(isoDate) {
  return isoDate ? dateFormat.format(new Date(`${isoDate}T00:00:00Z`)) : "";
}

/** One line about where a scholarship stands today. */
export function statusText(s) {
  switch (s.status) {
    case "OPEN":
      if (s.daysLeft === 0) return "Open · closes today";
      if (s.daysLeft === 1) return "Open · 1 day left";
      return `Open · ${s.daysLeft} days left`;
    case "UPCOMING":
      return `Opens ${formatDate(s.opensOn)}`;
    case "NOT_ANNOUNCED":
      return "Dates not announced yet";
    default:
      return `Closed on ${formatDate(s.deadline)}`;
  }
}

export const MATCH_TEXT = {
  ELIGIBLE: "You qualify",
  MAYBE: "Complete your profile to check",
  NOT_ELIGIBLE: "Not eligible",
};

/** One line under a card about how the student matches it. */
export function matchLine(match, { showHint = false } = {}) {
  const failed = match.checks.filter((c) => c.outcome === "NOT_MET");
  const unknown = match.checks.filter((c) => c.outcome === "UNKNOWN").length;
  switch (match.status) {
    case "ELIGIBLE":
      return match.toConfirm ? "✓ You qualify · one condition to confirm" : "✓ You qualify";
    case "MAYBE":
      return `? ${unknown} detail${unknown === 1 ? "" : "s"} missing from your profile`;
    default:
      if (showHint && failed.length === 1) return `✗ ${failed[0].hint}`;
      return `✗ Needs: ${failed[0].label}${failed.length > 1 ? ` (+${failed.length - 1} more)` : ""}`;
  }
}
