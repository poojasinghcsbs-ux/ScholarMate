"use client";

import Link from "next/link";
import { useEffect, useState } from "react";
import AdminPage from "../../components/AdminPage";
import { isAdmin } from "../../lib/admin";
import { apiRequest } from "../../lib/api";
import { APPLICATION_STATUSES, formatDate, formatDateTime, label } from "../../lib/labels";
import { useSession } from "../../lib/session";

function StatusChanger({ row, onSaved }) {
  const [status, setStatus] = useState(row.status);
  const [state, setState] = useState({ busy: false, error: "" });
  const save = async () => {
    setState({ busy: true, error: "" });
    try {
      await apiRequest(`/api/applications/${row.id}/status`, {
        method: "PATCH",
        body: JSON.stringify({ status }),
      });
      setState({ busy: false, error: "" });
      onSaved(status);
    } catch (error) {
      setState({ busy: false, error: error.message });
    }
  };
  return (
    <span className="status-changer">
      <select
        value={status}
        aria-label={`Status of application ${row.id}`}
        onChange={(e) => setStatus(e.target.value)}
      >
        {APPLICATION_STATUSES.map(([code, text]) => (
          <option key={code} value={code}>
            {text}
          </option>
        ))}
      </select>
      <button
        type="button"
        className="link-button"
        disabled={state.busy || status === row.status}
        onClick={save}
      >
        Save
      </button>
      {state.error && <small className="field-error">{state.error}</small>}
    </span>
  );
}

export default function AdminApplications() {
  const { signedIn, user } = useSession();
  const admin = signedIn && isAdmin(user);
  const [status, setStatus] = useState("");
  const [data, setData] = useState({ key: null, rows: [], error: "" });
  const [saved, setSaved] = useState("");
  const key = `${status}:${user?.id}`;
  const loading = admin && data.key !== key;

  useEffect(() => {
    if (!admin) return;
    let active = true;
    const query = status ? `?status=${status}` : "";
    apiRequest(`/api/admin/applications${query}`)
      .then((rows) => active && setData({ key, rows, error: "" }))
      .catch((error) => active && setData({ key, rows: [], error: error.message }));
    return () => {
      active = false;
    };
  }, [admin, status, key]);

  const updateRow = (row, next) => {
    setData({
      ...data,
      rows: data.rows.map((r) => (r.id === row.id ? { ...r, status: next } : r)),
    });
    setSaved(
      `${row.studentName}'s application is now "${label(APPLICATION_STATUSES, next)}". They have been notified.`,
    );
  };

  return (
    <AdminPage
      active="Tracked Applications"
      title="Tracked Applications"
      intro="Applications students track. Students update these themselves; change a status only when you know the result, for example from the provider. The student is notified."
    >
      <div className="admin-toolbar">
        <label className="field">
          Status
          <select value={status} onChange={(e) => setStatus(e.target.value)}>
            <option value="">All</option>
            {APPLICATION_STATUSES.map(([code, text]) => (
              <option key={code} value={code}>
                {text}
              </option>
            ))}
          </select>
        </label>
      </div>
      {saved && (
        <p className="form-alert info" role="status">
          {saved}
        </p>
      )}
      {data.error && (
        <p className="form-alert" role="alert">
          {data.error}
        </p>
      )}
      {loading ? (
        <p className="subcopy">Loading applications…</p>
      ) : data.rows.length === 0 ? (
        <section className="empty">
          <h2>No applications{status ? " with this status" : " yet"}</h2>
          <p>They appear here when students track scholarships.</p>
        </section>
      ) : (
        <div className="table-wrap">
          <table className="admin-table">
            <thead>
              <tr>
                <th scope="col">Student</th>
                <th scope="col">Scholarship</th>
                <th scope="col">Applied</th>
                <th scope="col">Last change</th>
                <th scope="col">Status</th>
              </tr>
            </thead>
            <tbody>
              {data.rows.map((r) => (
                <tr key={r.id}>
                  <td>
                    <b>{r.studentName}</b>
                    <small>Student #{r.studentId}</small>
                  </td>
                  <td>
                    <Link href={`/admin/scholarships/${r.scholarshipId}`}>
                      {r.scholarshipTitle}
                    </Link>
                  </td>
                  <td>
                    {r.appliedOn ? formatDate(r.appliedOn) : "–"}
                    {r.referenceNumber && <small>{r.referenceNumber}</small>}
                  </td>
                  <td>{r.updatedAt ? formatDateTime(r.updatedAt) : "–"}</td>
                  <td>
                    <StatusChanger
                      key={`${r.id}:${r.status}`}
                      row={r}
                      onSaved={(next) => updateRow(r, next)}
                    />
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </AdminPage>
  );
}
