import { apiRequest } from "./api";
import { CATEGORIES, EDUCATION_LEVELS, label } from "./labels";

export const isAdmin = (user) => user?.role === "ADMIN";

export const OPERATOR_TEXT = {
  GTE: "at least",
  LTE: "at most",
  EQ: "is",
  IN: "is one of",
  NOT_IN: "is not one of",
  BOOL: "is",
};

const GENDERS = [
  ["FEMALE", "Female"],
  ["MALE", "Male"],
  ["OTHER", "Other"],
];

/** How a rule value is shown, e.g. UNDERGRADUATE → "Undergraduate". */
export function valueText(field, value) {
  if (field === "EDUCATION_LEVEL") return label(EDUCATION_LEVELS, value);
  if (field === "CATEGORY") return label(CATEGORIES, value);
  if (field === "GENDER") return label(GENDERS, value);
  if (value === "true") return "Yes";
  if (value === "false") return "No";
  if (field === "ANNUAL_FAMILY_INCOME" && value !== "")
    return `₹${Number(value).toLocaleString("en-IN")}`;
  if (field.endsWith("PERCENTAGE") && value !== "") return `${value}%`;
  return value;
}

/** A first draft of the sentence students read, e.g. "Family income at most ₹2,50,000". */
export function suggestLabel(spec, operator, values) {
  if (!spec || !operator || !values.length || values.some((v) => v === "")) return "";
  const shown = values.map((v) => valueText(spec.field, v));
  if (spec.kind === "YES_NO") return `${spec.label}: ${shown[0]}`;
  const list =
    shown.length > 1 ? `${shown.slice(0, -1).join(", ")} or ${shown[shown.length - 1]}` : shown[0];
  // "is one of Kerala" reads badly: a single choice is just "is" / "is not".
  const words =
    shown.length === 1 && operator === "IN"
      ? "is"
      : shown.length === 1 && operator === "NOT_IN"
        ? "is not"
        : OPERATOR_TEXT[operator];
  return `${spec.label.replace(/ \(.*\)$/, "")} ${words} ${list}`;
}

/** Fetches an export with the login token and saves it as a file. */
export async function downloadCsv(name) {
  const text = await apiRequest(`/api/admin/exports/${name}.csv`);
  // The byte-order mark makes Excel read the file as UTF-8 (₹, names in Indian scripts).
  const body = typeof text === "string" && !text.startsWith("\uFEFF") ? `\uFEFF${text}` : text;
  const url = URL.createObjectURL(new Blob([body], { type: "text/csv;charset=utf-8" }));
  const link = document.createElement("a");
  link.href = url;
  link.download = `scholarmate-${name}-${new Date().toISOString().slice(0, 10)}.csv`;
  document.body.append(link);
  link.click();
  link.remove();
  setTimeout(() => URL.revokeObjectURL(url), 1000);
}
