"use client";

import Link from "next/link";
import { useEffect, useState } from "react";
import ApplicationCard from "../components/ApplicationCard";
import DocumentLocker from "../components/DocumentLocker";
import Portal from "../components/Portal";
import { apiRequest } from "../lib/api";
import { APPLICATION_GROUPS } from "../lib/labels";
import { useSession } from "../lib/session";

const TABS = ["Applications", "My Documents"];

export default function Applications() {
  const { ready, signedIn, user } = useSession();
  const [data, setData] = useState({ user: null, applications: [], documents: [], error: "" });
  const [tab, setTab] = useState(TABS[0]);
  const [group, setGroup] = useState("ALL");
  const [reloads, setReloads] = useState(0);
  const loading = signedIn && data.user !== user;

  useEffect(() => {
    if (!signedIn) return;
    let active = true;
    Promise.all([
      apiRequest("/api/students/me/applications"),
      apiRequest("/api/students/me/documents"),
    ])
      .then(
        ([applications, documents]) =>
          active && setData({ user, applications, documents, error: "" }),
      )
      .catch(
        (error) =>
          active && setData({ user, applications: [], documents: [], error: error.message }),
      );
    return () => {
      active = false;
    };
  }, [signedIn, user, reloads]);

  const { applications, documents } = data;
  const shown = applications.filter(APPLICATION_GROUPS.find(([code]) => code === group)[2]);
  const suggestions = [
    ...new Set(applications.flatMap((a) => a.checklist.map((i) => i.name))),
  ].sort();

  const replace = (updated) =>
    setData({
      ...data,
      applications: applications.map((a) => (a.id === updated.id ? updated : a)),
    });
  const remove = (id) =>
    setData({ ...data, applications: applications.filter((a) => a.id !== id) });
  const setDocuments = (next) => {
    setData({ ...data, documents: next });
    // A deleted document is taken off every checklist on the server; fetch the new state.
    if (next.length < documents.length) setReloads((n) => n + 1);
  };

  return (
    <Portal active="My Applications">
      <div className="page">
        <div className="heading-row">
          <div>
            <h1 className="page-title">My Applications</h1>
            <p className="subcopy">
              Apply on each scholarship&apos;s official portal, then keep track of it here: status,
              documents and every change.
            </p>
          </div>
          <Link href="/recommendations" className="primary">
            Find ones you qualify for →
          </Link>
        </div>

        {!ready || loading ? (
          <p className="subcopy">Loading your applications…</p>
        ) : !signedIn ? (
          <section className="empty">
            <h2>Log in to see your applications</h2>
            <p>Track the scholarships you apply for and keep your documents in one place.</p>
            <Link className="primary" href="/login?next=/applications">
              Log In
            </Link>
          </section>
        ) : data.error ? (
          <p className="form-alert" role="alert">
            {data.error}
          </p>
        ) : (
          <>
            <div className="tabbar" role="tablist" aria-label="My Applications">
              {TABS.map((t) => (
                <button
                  key={t}
                  type="button"
                  role="tab"
                  aria-selected={tab === t}
                  className={tab === t ? "active" : ""}
                  onClick={() => setTab(t)}
                >
                  {t} ({t === "Applications" ? applications.length : documents.length})
                </button>
              ))}
            </div>

            {tab === "My Documents" ? (
              <DocumentLocker
                documents={documents}
                suggestions={suggestions}
                onChange={setDocuments}
              />
            ) : applications.length === 0 ? (
              <section className="empty">
                <h2>No applications yet</h2>
                <p>
                  Open a scholarship and choose &ldquo;Track in My Applications&rdquo; to follow it
                  here.
                </p>
                <Link className="primary" href="/recommendations">
                  See scholarships you qualify for
                </Link>
              </section>
            ) : (
              <>
                <div className="chips filter-chips" role="group" aria-label="Show">
                  {APPLICATION_GROUPS.map(([code, text, test]) => (
                    <button
                      key={code}
                      type="button"
                      aria-pressed={group === code}
                      className={group === code ? "active" : ""}
                      onClick={() => setGroup(code)}
                    >
                      {text} ({applications.filter(test).length})
                    </button>
                  ))}
                </div>
                {shown.length ? (
                  shown.map((a) => (
                    <ApplicationCard
                      key={a.id}
                      application={a}
                      documents={documents}
                      onChange={replace}
                      onRemove={remove}
                    />
                  ))
                ) : (
                  <p className="subcopy">Nothing here yet.</p>
                )}
              </>
            )}
          </>
        )}
      </div>
    </Portal>
  );
}
