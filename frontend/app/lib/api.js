export const API_BASE_URL = process.env.NEXT_PUBLIC_API_BASE_URL || "http://localhost:8080";

export function getAuthToken() {
  return typeof window === "undefined" ? null : localStorage.getItem("scholarMateToken");
}

export function clearAuth() {
  if (typeof window === "undefined") return;
  ["scholarMateToken", "scholarMateSession", "scholarMateAccount", "scholarMateProfile"].forEach(
    (key) => localStorage.removeItem(key),
  );
}

export async function apiRequest(path, options = {}) {
  const token = getAuthToken();
  const headers = new Headers(options.headers || {});
  if (options.body && !headers.has("Content-Type")) {
    headers.set("Content-Type", "application/json");
  }
  if (token) headers.set("Authorization", `Bearer ${token}`);

  const response = await fetch(`${API_BASE_URL}${path}`, { ...options, headers });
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
    const message = data?.message || data?.error || `Request failed (${response.status})`;
    const error = new Error(message);
    error.status = response.status;
    error.validationErrors = data?.validationErrors;
    throw error;
  }
  return data;
}
