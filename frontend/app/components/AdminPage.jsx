"use client";

import Link from "next/link";
import Portal from "./Portal";
import { isAdmin } from "../lib/admin";
import { useSession } from "../lib/session";

/** Wraps an admin page: only the ScholarMate team sees its content. */
export default function AdminPage({ active, title, intro, actions, children }) {
  const { ready, signedIn, user } = useSession();
  return (
    <Portal active={active}>
      <div className="page">
        <div className="heading-row">
          <div>
            <h1 className="page-title">{title}</h1>
            {intro && <p className="subcopy">{intro}</p>}
          </div>
          {ready && isAdmin(user) && actions}
        </div>
        {!ready ? (
          <p className="subcopy">Loading…</p>
        ) : !signedIn ? (
          <section className="empty">
            <h2>Log in as an admin</h2>
            <p>This area is for the ScholarMate team.</p>
            <Link href="/login?next=/admin" className="primary">
              Log In
            </Link>
          </section>
        ) : !isAdmin(user) ? (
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
