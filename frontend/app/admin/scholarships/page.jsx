"use client";

import Link from "next/link";
import { useEffect, useState } from "react";
import AdminPage from "../../components/AdminPage";
import { isAdmin } from "../../lib/admin";
import { apiRequest } from "../../lib/api";
import { formatDate } from "../../lib/labels";
import { useSession } from "../../lib/session";

const STATUS_TEXT = {
  OPEN: "Open",
  UPCOMING: "Opening soon",
  NOT_ANNOUNCED: "Dates not announced",
  CLOSED: "Last date passed",
};

const SHOW = [
  ["ALL", "All"],
  ["SHOWN", "Shown to students"],
  ["HIDDEN", "Closed by admin"],
];

export default function AdminScholarships() {
  const { signedIn, user } = useSession();
  const admin = signedIn && isAdmin(user);
  const [data, setData] = useState({ user: null, rows: [], error: "" });
  const [query, setQuery] = useState("");
  const [show, setShow] = useState("ALL");
  const [busy, setBusy] = useState(null);
  const loading = admin && data.user !== user;

  useEffect(() => {
    if (!admin) return;
    let active = true;
    apiRequest("/api/admin/scholarships")
      .then((rows) => active && setData({ user, rows, error: "" }))
      .catch((error) => active && setData({ user, rows: [], error: error.message }));
    return () => {
      active = false;
    };
  }, [admin, user]);

  const setActive = async (row, makeActive) => {
    setBusy(row.id);
    try {
      const updated = await apiRequest(
        `/api/admin/scholarships/${row.id}/${makeActive ? "reopen" : "close"}`,
        { method: "POST" },
      );
      setData({
        ...data,
        rows: data.rows.map((r) => (r.id === row.id ? { ...r, active: updated.active } : r)),
        error: "",
      });
    } catch (error) {
      setData({ ...data, error: error.message });
    } finally {
      setBusy(null);
    }
  };

  const words = query.trim().toLowerCase().split(/\s+/).filter(Boolean);
  const rows = data.rows
    .filter((r) => show === "ALL" || (show === "SHOWN") === r.active)
    .filter((r) =>
      words.every((w) => `${r.title} ${r.provider} ${r.slug}`.toLowerCase().includes(w)),
    );

  return (
    <AdminPage
      active="Manage Scholarships"
      title="Manage Scholarships"
      intro="Add, edit and close scholarships. Closing hides one from students and stops its reminders; nothing is deleted."
      actions={
        <Link href="/admin/scholarships/new" className="primary">
          Add a scholarship
        </Link>
      }
    >
      {loading ? (
        <p className="subcopy">Loading scholarships…</p>
      ) : (
        <>
          <div className="admin-toolbar">
            <label className="field">
              Search
              <input
                type="search"
                value={query}
                placeholder="Name, provider or web name"
                onChange={(e) => setQuery(e.target.value)}
              />
            </label>
            <div className="filter-chips" role="group" aria-label="Show">
              {SHOW.map(([code, text]) => (
                <button
                  key={code}
                  type="button"
                  className={show === code ? "active" : ""}
                  aria-pressed={show === code}
                  onClick={() => setShow(code)}
                >
                  {text}
                </button>
              ))}
            </div>
          </div>
          {data.error && (
            <p className="form-alert" role="alert">
              {data.error}
            </p>
          )}
          <p className="subcopy">
            {rows.length} of {data.rows.length} scholarships
          </p>
          <div className="table-wrap">
            <table className="admin-table">
              <thead>
                <tr>
                  <th scope="col">Scholarship</th>
                  <th scope="col">Last date</th>
                  <th scope="col">Rules</th>
                  <th scope="col">Tracked by</th>
                  <th scope="col">
                    <span className="visually-hidden">Actions</span>
                  </th>
                </tr>
              </thead>
              <tbody>
                {rows.map((r) => (
                  <tr key={r.id} className={r.active ? "" : "inactive"}>
                    <td>
                      <Link href={`/admin/scholarships/${r.id}`}>
                        <b>{r.title}</b>
                      </Link>
                      <small>{r.provider}</small>
                    </td>
                    <td>
                      {r.deadline ? formatDate(r.deadline) : "Not announced"}
                      <small>{r.active ? STATUS_TEXT[r.status] : "Closed by admin · hidden"}</small>
                    </td>
                    <td>{r.rules}</td>
                    <td>{r.trackedBy}</td>
                    <td className="row-actions">
                      <Link href={`/admin/scholarships/${r.id}`} className="link-button">
                        Edit
                      </Link>
                      <button
                        type="button"
                        className="link-button muted"
                        disabled={busy === r.id}
                        onClick={() => setActive(r, !r.active)}
                      >
                        {r.active ? "Close" : "Reopen"}
                      </button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </>
      )}
    </AdminPage>
  );
}
