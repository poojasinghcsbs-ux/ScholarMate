"use client";

import Link from "next/link";
import { useRouter } from "next/navigation";
import { useEffect, useState } from "react";
import Portal from "../components/Portal";
import { apiRequest } from "../lib/api";
import { NOTIFICATION_ICONS, notificationsChanged, timeAgo } from "../lib/notifications";
import { useSession } from "../lib/session";

export default function Notifications() {
  const router = useRouter();
  const { ready, signedIn, user } = useSession();
  const [data, setData] = useState({ user: null, items: [], error: "" });
  const loading = signedIn && data.user !== user;

  useEffect(() => {
    if (!signedIn) return;
    let active = true;
    apiRequest("/api/notifications")
      .then((items) => active && setData({ user, items, error: "" }))
      .catch((error) => active && setData({ user, items: [], error: error.message }));
    return () => {
      active = false;
    };
  }, [signedIn, user]);

  const items = data.items;
  const unread = items.filter((n) => !n.read).length;

  const markAllRead = async () => {
    try {
      await apiRequest("/api/notifications/read-all", { method: "POST" });
      setData({ ...data, items: items.map((n) => ({ ...n, read: true })), error: "" });
      notificationsChanged();
    } catch (error) {
      setData({ ...data, error: error.message });
    }
  };

  const open = async (n) => {
    if (!n.read) {
      try {
        await apiRequest(`/api/notifications/${n.id}/read`, { method: "POST" });
        notificationsChanged();
      } catch {
        // Still open the page; it stays unread and can be marked later.
      }
    }
    if (n.link) router.push(n.link);
    else setData({ ...data, items: items.map((i) => (i.id === n.id ? { ...i, read: true } : i)) });
  };

  return (
    <Portal active="Notifications">
      <div className="page">
        <div className="heading-row">
          <div>
            <h1 className="page-title">Notifications</h1>
            <p className="subcopy">
              Reminders before last dates, new scholarships that match you, renewals and updates to
              your applications.
            </p>
          </div>
          {unread > 0 && (
            <button type="button" className="secondary" onClick={markAllRead}>
              Mark all as read
            </button>
          )}
        </div>

        {!ready || loading ? (
          <p className="subcopy">Loading notifications…</p>
        ) : !signedIn ? (
          <section className="empty">
            <h2>Log in to see your notifications</h2>
            <p>Reminders and updates are kept for your account.</p>
            <Link href="/login?next=/notifications" className="primary">
              Log In
            </Link>
          </section>
        ) : (
          <>
            {data.error && (
              <p className="form-alert" role="alert">
                {data.error}
              </p>
            )}
            {items.length === 0 && !data.error ? (
              <section className="empty">
                <h2>Nothing yet</h2>
                <p>
                  Track a scholarship in My Applications and we&apos;ll remind you 30, 7 and 1 days
                  before its last date. Complete your profile to hear about new matches.
                </p>
                <Link href="/recommendations" className="primary">
                  See scholarships for you
                </Link>
              </section>
            ) : (
              <ul className="notification-list">
                {items.map((n) => (
                  <li key={n.id} className={n.read ? "" : "unread"}>
                    <button type="button" onClick={() => open(n)}>
                      <i aria-hidden="true">{NOTIFICATION_ICONS[n.type] || "♧"}</i>
                      <span>
                        <b>{n.title}</b>
                        <span>{n.body}</span>
                        <small>
                          {timeAgo(n.createdAt)}
                          {!n.read && <span className="visually-hidden"> · unread</span>}
                        </small>
                      </span>
                    </button>
                  </li>
                ))}
              </ul>
            )}
            <p className="subcopy small-note">
              Choose which of these we also email you in <Link href="/settings">Settings</Link>.
            </p>
          </>
        )}
      </div>
    </Portal>
  );
}
