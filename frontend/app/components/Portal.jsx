"use client";
import Link from "next/link";
import Image from "next/image";
import { useRouter } from "next/navigation";
import sideArt from "../../public/assets/profile-sidebar.jpeg";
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
/** "Priya Test" → "PT", for the round avatar in the top bar. */
function initials(name) {
  const parts = (name || "").trim().split(/\s+/).filter(Boolean);
  return (parts[0]?.[0] || "") + (parts.length > 1 ? parts[parts.length - 1][0] : "");
}

/**
 * The frame of every signed-in page: menu, top bar, and the page's browser-tab title
 * ("title", or the menu label in "active").
 */
export default function Portal({ children, active = "Dashboard", title }) {
  const router = useRouter();
  const { ready, signedIn, user } = useSession();
  const admin = isAdmin(user);
  const unread = useUnreadCount();
  const unreadLabel = unread > 99 ? "99+" : String(unread);
  const logout = () => {
    clearSession();
    router.replace("/login");
  };
  const name = ready && signedIn ? user.fullName : "";
  return (
    <div className="portal-shell">
      <title>{`${title || active} · ScholarMate`}</title>
      <aside className="portal-sidebar">
        <Link className="portal-brand" href="/home">
          <span aria-hidden="true">🎓</span>
          <b>
            ScholarMate<small>Learn Today, Lead Tomorrow</small>
          </b>
        </Link>
        <nav aria-label="Main">
          {(admin ? adminLinks : links).map(([icon, label, href]) => (
            <Link
              className={active === label ? "active" : ""}
              aria-current={active === label ? "page" : undefined}
              href={href}
              key={href}
            >
              <i aria-hidden="true">{icon}</i>
              {label}
              {label === "Notifications" && unread > 0 && (
                <em aria-label={`${unread} unread`}>{unreadLabel}</em>
              )}
            </Link>
          ))}
        </nav>
        <Image
          src={sideArt}
          className="side-art"
          alt="Small steps, big opportunities"
          sizes="220px"
        />
        {signedIn && (
          <button type="button" className="logout" onClick={logout}>
            <span aria-hidden="true">⇥</span> Log out
          </button>
        )}
      </aside>
      <main className="portal-main" id="main">
        <header className="portal-topbar">
          <Link href="/scholarships" className="search">
            <span aria-hidden="true">⌕</span>{" "}
            <span>Search scholarships, providers, or keywords...</span>
          </Link>
          {signedIn && (
            <Link
              className="notification"
              href="/notifications"
              aria-label={unread > 0 ? `Notifications, ${unread} unread` : "Notifications"}
            >
              <span aria-hidden="true">♧</span>
              {unread > 0 && <b aria-hidden="true">{unreadLabel}</b>}
            </Link>
          )}
          <span className="avatar" aria-hidden="true">
            {initials(name) || "♙"}
          </span>
          <span className="top-student">
            <strong>{name || "Guest Student"}</strong>
            <small>{admin ? "Admin" : signedIn ? "Student" : "Browse scholarships"}</small>
          </span>
          {ready && !signedIn && (
            <Link href="/login" className="secondary top-login">
              Log in
            </Link>
          )}
        </header>
        {children}
      </main>
    </div>
  );
}
