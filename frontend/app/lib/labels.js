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
