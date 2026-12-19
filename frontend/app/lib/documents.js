import { API_BASE_URL, apiRequest } from "./api";

export const MAX_UPLOAD_BYTES = 5 * 1024 * 1024;
export const ACCEPTED_FILES = ".pdf,.jpg,.jpeg,.png,application/pdf,image/jpeg,image/png";

/**
 * Opens a document in a new tab through a link that works for a few minutes. The tab is opened
 * first, while the click still counts as the student's, so pop-up blockers allow it.
 */
export async function openDocument(id) {
  const tab = window.open("", "_blank");
  try {
    const { url } = await apiRequest(`/api/students/me/documents/${id}/link`, { method: "POST" });
    if (tab) {
      tab.opener = null;
      tab.location.href = `${API_BASE_URL}${url}`;
    } else {
      // The API's address, not a page of this app (the linter can't tell).
      // eslint-disable-next-line @next/next/no-location-assign-relative-destination
      window.location.href = `${API_BASE_URL}${url}`;
    }
  } catch (error) {
    tab?.close();
    throw error;
  }
}
