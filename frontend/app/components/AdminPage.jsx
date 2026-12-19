"use client";

import Link from "next/link";
import { usePathname } from "next/navigation";
import Portal from "./Portal";
import { isAdmin } from "../lib/admin";
import { useSession } from "../lib/session";

/** Wraps an admin page: only the ScholarMate team sees its content. */
export default function AdminPage({ active, title, intro, actions, children }) {
  const { ready, signedIn, user } = useSession();
  const admin = ready && isAdmin(user);
  const here = usePathname();
  return (
    <Portal active={active} title={admin ? title : "Admin area"}>
      <div className="page">
        <div className="heading-row">
          <div>
            {/* Only the team sees what the page is for; everyone else gets "Admin area". */}
            <h1 className="page-title">{admin ? title : "Admin area"}</h1>
            {admin && intro && <p className="subcopy">{intro}</p>}
          </div>
          {admin && actions}
        </div>
        {!ready ? (
          <p className="subcopy">Loading…</p>
        ) : !signedIn ? (
          <section className="empty">
            <h2>Log in as an admin</h2>
            <p>This area is for the ScholarMate team.</p>
            <Link href={`/login?next=${encodeURIComponent(here)}`} className="primary">
              Log In
            </Link>
          </section>
        ) : !admin ? (
          <section className="empty">
            <h2>This area is for the ScholarMate team</h2>
            <p>Your account is a student account.</p>
            <Link href="/dashboard" className="primary">
              Go to your dashboard
            </Link>
          </section>
        ) : (
          children
        )}
      </div>
    </Portal>
  );
}
