"use client";

import { useEffect, useState } from "react";
import { apiRequest } from "./api";
import { useSession } from "./session";

const CHANGED = "scholarmate:notifications-changed";

/** Tells every unread badge on the page to fetch the count again. */
export function notificationsChanged() {
  window.dispatchEvent(new Event(CHANGED));
}

/** Unread notifications for the signed-in user; refreshed every 2 minutes and after changes. */
export function useUnreadCount() {
  const { signedIn, user } = useSession();
  const [result, setResult] = useState({ user: null, unread: 0 });

  useEffect(() => {
    if (!signedIn) return;
    let active = true;
    const load = () =>
      apiRequest("/api/notifications/unread-count")
        .then((data) => active && setResult({ user, unread: data.unread }))
        .catch(() => {});
    load();
    const timer = setInterval(load, 120_000);
    window.addEventListener(CHANGED, load);
    return () => {
      active = false;
      clearInterval(timer);
      window.removeEventListener(CHANGED, load);
    };
  }, [signedIn, user]);

  return signedIn && result.user === user ? result.unread : 0;
}

export const NOTIFICATION_ICONS = {
  DEADLINE: "◷",
  NEW_MATCH: "✦",
  RENEWAL: "↻",
  STATUS: "▣",
};

/** "2 hours ago", "yesterday", or a date for older ones. */
export function timeAgo(instant, now = Date.now()) {
  const minutes = Math.round((now - new Date(instant).getTime()) / 60_000);
  if (minutes < 1) return "just now";
  if (minutes < 60) return `${minutes} min ago`;
  const hours = Math.round(minutes / 60);
  if (hours < 24) return `${hours} hour${hours === 1 ? "" : "s"} ago`;
  const days = Math.round(hours / 24);
  if (days === 1) return "yesterday";
  if (days < 7) return `${days} days ago`;
  return new Intl.DateTimeFormat("en-IN", {
    day: "numeric",
    month: "short",
    year: "numeric",
  }).format(new Date(instant));
}
