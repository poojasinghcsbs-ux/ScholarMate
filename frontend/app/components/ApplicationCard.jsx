"use client";

import Link from "next/link";
import { useState } from "react";
import { apiRequest } from "../lib/api";
import { openDocument } from "../lib/documents";
import { describeError } from "../lib/formErrors";
import {
  APPLICATION_STATUSES,
  formatDate,
  formatDateTime,
  label,
  statusText,
  todayInIndia,
} from "../lib/labels";
import { FormField } from "./FormField";

const formOf = (a) => ({
  status: a.status,
  appliedOn: a.appliedOn ?? "",
  referenceNumber: a.referenceNumber ?? "",
  notes: a.notes ?? "",
});

function Checklist({ application, documents, onChange }) {
  const [busy, setBusy] = useState(null);
  const [error, setError] = useState("");
  const ready = application.checklist.filter((i) => i.ready).length;

  const update = async (item, ready, documentId) => {
    setBusy(item.position);
    setError("");
    try {
      onChange(
        await apiRequest(
          `/api/students/me/applications/${application.id}/checklist/${item.position}`,
          { method: "PUT", body: JSON.stringify({ ready, documentId }) },
        ),
      );
    } catch (e) {
      setError(e.message);
    } finally {
      setBusy(null);
    }
  };

  const open = (id) => openDocument(id).catch((e) => setError(e.message));

  return (
    <section className="checklist">
      <h3>
        Documents{" "}
        <small>
          {ready} of {application.checklist.length} ready
        </small>
      </h3>
      <div className="progress-bar" aria-hidden="true">
        <span style={{ width: `${(100 * ready) / (application.checklist.length || 1)}%` }} />
      </div>
      <ul>
        {application.checklist.map((item) => (
          <li key={item.position} className={item.ready ? "ready" : ""}>
            <label className="check-row">
              <input
                type="checkbox"
                checked={item.ready}
                disabled={busy === item.position}
                onChange={(e) =>
                  update(item, e.target.checked, e.target.checked ? item.documentId : null)
                }
              />
              {item.name}
            </label>
            <div className="checklist-doc">
              {item.documentId ? (
                <>
                  <button
                    type="button"
                    className="link-button"
                    onClick={() => open(item.documentId)}
                  >
                    {item.documentTitle} ↗
                  </button>
                  <button
                    type="button"
                    className="link-button muted"
                    disabled={busy === item.position}
                    onClick={() => update(item, true, null)}
                    aria-label={`Remove ${item.documentTitle} from ${item.name}`}
                  >
                    Remove
                  </button>
                </>
              ) : (
                documents.length > 0 && (
                  <select
                    aria-label={`Attach a document for ${item.name}`}
                    value=""
                    disabled={busy === item.position}
                    onChange={(e) => update(item, true, Number(e.target.value))}
                  >
                    <option value="">Attach from My Documents…</option>
                    {documents.map((d) => (
                      <option value={d.id} key={d.id}>
                        {d.title}
                      </option>
                    ))}
                  </select>
                )
              )}
            </div>
          </li>
        ))}
      </ul>
      {error && (
        <p className="form-alert" role="alert">
          {error}
        </p>
      )}
    </section>
  );
}

function History({ history }) {
  return (
    <details className="history">
      <summary>Status history ({history.length})</summary>
      <ol>
        {history.map((h, i) => (
          <li key={i}>
            {h.from ? (
              <>
                {label(APPLICATION_STATUSES, h.from)} → <b>{label(APPLICATION_STATUSES, h.to)}</b>
              </>
            ) : (
              <>
                Added as <b>{label(APPLICATION_STATUSES, h.to)}</b>
              </>
            )}
            <small>
              {formatDateTime(h.at)}
              {h.by === "ADMIN"
                ? " · by the ScholarMate team"
                : h.by === "STUDENT"
                  ? " · by you"
                  : ""}
            </small>
          </li>
        ))}
      </ol>
    </details>
  );
}

/** One tracked application. Calls onChange with the updated application, onRemove after removal. */
export default function ApplicationCard({ application: a, documents, onChange, onRemove }) {
  const s = a.scholarship;
  const [form, setForm] = useState(() => formOf(a));
  const [saved, setSaved] = useState(() => formOf(a));
  const [state, setState] = useState({ busy: false, message: "", errors: {}, error: "" });
  const [confirmRemove, setConfirmRemove] = useState(false);
  const dirty = JSON.stringify(form) !== JSON.stringify(saved);
  const set = (name) => (e) => setForm({ ...form, [name]: e.target.value });

  const save = async (e) => {
    e.preventDefault();
    setState({ busy: true, message: "", errors: {}, error: "" });
    try {
      const updated = await apiRequest(`/api/students/me/applications/${a.id}`, {
        method: "PUT",
        body: JSON.stringify({ ...form, appliedOn: form.appliedOn || null }),
      });
      setForm(formOf(updated));
      setSaved(formOf(updated));
      onChange(updated);
      setState({ busy: false, message: "Saved.", errors: {}, error: "" });
    } catch (error) {
      const { form: message, fields } = describeError(error);
      setState({ busy: false, message: "", errors: fields, error: message });
    }
  };

  const remove = async () => {
    setState({ ...state, busy: true, error: "" });
    try {
      await apiRequest(`/api/students/me/applications/${a.id}`, { method: "DELETE" });
      onRemove(a.id);
    } catch (error) {
      setState({ ...state, busy: false, error: error.message });
    }
  };

  return (
    <article className="panel application-card">
      <header>
        <div>
          <h2>
            <Link href={`/scholarships/${s.slug}`}>{s.title}</Link>
          </h2>
          <p className="subcopy">
            {s.provider} ·{" "}
            {s.deadline ? `Last date ${formatDate(s.deadline)}` : "Last date not announced"}
          </p>
        </div>
        <div className="badge-row">
          <span className={`status-badge ${s.status.toLowerCase()}`}>{statusText(s)}</span>
          <span className={`status-badge app-${a.status.toLowerCase()}`}>
            {label(APPLICATION_STATUSES, a.status)}
          </span>
        </div>
      </header>

      <div className="application-body">
        <form className="application-form" onSubmit={save} noValidate>
          <FormField label="Status" as="select" value={form.status} onChange={set("status")}>
            {APPLICATION_STATUSES.map(([code, text]) => (
              <option value={code} key={code}>
                {text}
              </option>
            ))}
          </FormField>
          <FormField
            label="Applied on"
            type="date"
            max={todayInIndia()}
            value={form.appliedOn}
            onChange={set("appliedOn")}
            error={state.errors.appliedOn}
          />
          <FormField
            label="Application number"
            hint="From the official portal, e.g. your NSP application ID"
            value={form.referenceNumber}
            maxLength={100}
            onChange={set("referenceNumber")}
            error={state.errors.referenceNumber}
          />
          <FormField
            label="Notes"
            as="textarea"
            rows={3}
            maxLength={1000}
            value={form.notes}
            onChange={set("notes")}
            error={state.errors.notes}
          />
          {state.error && (
            <p className="form-alert" role="alert">
              {state.error}
            </p>
          )}
          <div className="form-actions">
            <button type="submit" className="primary" disabled={!dirty || state.busy}>
              {state.busy ? "Saving…" : "Save"}
            </button>
            <span role="status" className="form-note">
              {!dirty && state.message}
            </span>
          </div>
        </form>
        <Checklist application={a} documents={documents} onChange={onChange} />
      </div>

      <footer>
        <History history={a.history} />
        <div className="application-actions">
          <a className="secondary" href={a.applyUrl} target="_blank" rel="noopener noreferrer">
            Official portal ↗
          </a>
          {confirmRemove ? (
            <span className="confirm-row" role="group" aria-label="Confirm stop tracking">
              Remove it and its checklist?
              <button type="button" className="danger" onClick={remove} disabled={state.busy}>
                Yes, stop tracking
              </button>
              <button type="button" className="link-button" onClick={() => setConfirmRemove(false)}>
                Keep
              </button>
            </span>
          ) : (
            <button
              type="button"
              className="link-button muted"
              onClick={() => setConfirmRemove(true)}
            >
              Stop tracking
            </button>
          )}
        </div>
      </footer>
    </article>
  );
}
