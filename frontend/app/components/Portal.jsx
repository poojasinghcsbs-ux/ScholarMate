"use client";
import Link from "next/link";
import { useMemo } from "react";
import { isAdmin } from "../lib/admin";
import { useUnreadCount } from "../lib/notifications";
import { clearSession, useSession } from "../lib/session";
const links = [
  ["⌂", "Dashboard", "/dashboard"],
  ["⌕", "Find Scholarships", "/scholarships"],
  ["▣", "My Applications", "/applications"],
  ["↻", "Renewal Tracking", "/renewals"],
  ["◷", "Deadlines", "/deadlines"],
  ["✦", "AI Recommendations", "/recommendations"],
  ["♙", "My Profile", "/profile"],
  ["♧", "Notifications", "/notifications"],
  ["⚙", "Settings", "/settings"],
];
const adminLinks = [
  ["▤", "Overview", "/admin"],
  ["✎", "Manage Scholarships", "/admin/scholarships"],
  ["▣", "Tracked Applications", "/admin/applications"],
  ["⌕", "Find Scholarships", "/scholarships"],
  ["♧", "Notifications", "/notifications"],
  ["⚙", "Settings", "/settings"],
];
const fallback =
  "data:image/svg+xml,%3Csvg xmlns='http://www.w3.org/2000/svg' viewBox='0 0 100 100'%3E%3Crect width='100' height='100' fill='%23dedde0'/%3E%3Ccircle cx='50' cy='38' r='18' fill='white'/%3E%3Cpath d='M15 92c5-25 20-37 35-37s30 12 35 37' fill='white'/%3E%3C/svg%3E";
/**
 * The signed-in student for pages not yet moved to useSession(): the profile copy saved by the
 * Profile page, with the account name as a fallback.
 */
export function useStudent() {
  const { ready, signedIn, user, profile } = useSession();
  const student = useMemo(
    () => (signedIn ? { fullName: user.fullName, email: user.email, ...profile } : {}),
    [signedIn, user, profile],
  );
  return { ready, student, signedIn };
}
export default function Portal({ children, active = "Dashboard" }) {
  const { ready, student, signedIn } = useStudent();
  const { user } = useSession();
  const admin = isAdmin(user);
  const unread = useUnreadCount();
  const unreadLabel = unread > 99 ? "99+" : String(unread);
  const logout = () => {
    clearSession();
    window.location.href = "/login";
  };
  return (
    <div className="portal-shell">
      <aside className="portal-sidebar">
        <Link className="portal-brand" href="/home">
          <span>🎓</span>
          <b>
            ScholarMate<small>Learn Today, Lead Tomorrow</small>
          </b>
        </Link>
        <nav>
          {(admin ? adminLinks : links).map(([icon, label, href]) => (
            <Link className={active === label ? "active" : ""} href={href} key={href}>
              <i>{icon}</i>
              {label}
              {label === "Notifications" && unread > 0 && (
                <em aria-label={`${unread} unread`}>{unreadLabel}</em>
              )}
            </Link>
          ))}
        </nav>
        <img
          src="/assets/profile-sidebar.jpeg"
          className="side-art"
          alt="Small steps, big opportunities"
        />
        <button className="logout" onClick={logout}>
          ⇥ Logout
        </button>
      </aside>
      <main className="portal-main">
        <header className="portal-topbar">
          <Link href="/scholarships" className="search">
            ⌕ <span>Search scholarships, providers, or keywords...</span>
          </Link>
          <Link
            className="notification"
            href="/notifications"
            aria-label={unread > 0 ? `Notifications, ${unread} unread` : "Notifications"}
          >
            ♧{unread > 0 && <b>{unreadLabel}</b>}
          </Link>
          <img src={student.photo || fallback} alt="" />
          <span className="top-student">
            <strong>{ready && signedIn ? student.fullName || "Student" : "Guest Student"}</strong>
            <small>{admin ? "Admin" : signedIn ? "Student" : "Browse scholarships"}</small>
          </span>
        </header>
        {children}
      </main>
    </div>
  );
}
