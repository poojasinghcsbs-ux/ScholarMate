import { clearSession, getSession } from "./session";

export const API_BASE_URL = process.env.NEXT_PUBLIC_API_BASE_URL || "http://localhost:8080";

export function getAuthToken() {
  return getSession().token;
}

/** @deprecated use clearSession from ./session */
export const clearAuth = clearSession;

/**
 * Calls the ScholarMate API. On failure it throws an Error with:
 * - message: text that can be shown to the student
 * - status: the HTTP status (0 when the server could not be reached)
 * - validationErrors: { field: message } for form errors
 * - retryAfter: seconds to wait, for 429 responses
 */
export async function apiRequest(path, options = {}) {
  const token = getAuthToken();
  const headers = new Headers(options.headers || {});
  // FormData (file uploads) sets its own multipart Content-Type with the boundary.
  if (options.body && !(options.body instanceof FormData) && !headers.has("Content-Type")) {
    headers.set("Content-Type", "application/json");
  }
  if (token) headers.set("Authorization", `Bearer ${token}`);

  let response;
  try {
    response = await fetch(`${API_BASE_URL}${path}`, { ...options, headers });
  } catch {
    const error = new Error(
      "Can't reach the ScholarMate server. Check your connection and try again.",
    );
    error.status = 0;
    throw error;
  }

  const text = await response.text();
  let data = null;
  if (text) {
    try {
      data = JSON.parse(text);
    } catch {
      data = text;
    }
  }

  if (!response.ok) {
    // A token that has expired or was rejected: end the session and ask for a new login.
    if (response.status === 401 && token && typeof window !== "undefined") {
      clearSession();
      const here = window.location.pathname + window.location.search;
      // A full page load on purpose: it drops everything the signed-out page had in memory.
      // eslint-disable-next-line @next/next/no-location-assign-relative-destination
      window.location.assign(`/login?expired=1&next=${encodeURIComponent(here)}`);
    }
    const error = new Error(data?.message || `Something went wrong (${response.status}).`);
    error.status = response.status;
    error.validationErrors = data?.validationErrors;
    const retryAfter = Number(response.headers.get("Retry-After"));
    if (retryAfter > 0) error.retryAfter = retryAfter;
    throw error;
  }
  return data;
}
