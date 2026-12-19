"use client";

import { useRef, useState } from "react";
import { apiRequest } from "../lib/api";
import { ACCEPTED_FILES, MAX_UPLOAD_BYTES, openDocument } from "../lib/documents";
import { describeError } from "../lib/formErrors";
import { formatDateTime, formatSize } from "../lib/labels";
import { FormField } from "./FormField";

const TYPE_LABEL = { "application/pdf": "PDF", "image/jpeg": "JPG", "image/png": "PNG" };

function DocumentRow({ doc, onDeleted, onError }) {
  const [confirm, setConfirm] = useState(false);
  const [busy, setBusy] = useState(false);

  const remove = async () => {
    setBusy(true);
    try {
      await apiRequest(`/api/students/me/documents/${doc.id}`, { method: "DELETE" });
      onDeleted(doc.id);
    } catch (e) {
      onError(e.message);
      setBusy(false);
    }
  };

  return (
    <li className="document-row">
      <i aria-hidden="true">{TYPE_LABEL[doc.contentType]}</i>
      <span>
        <b>{doc.title}</b>
        <small>
          {doc.fileName} · {formatSize(doc.sizeBytes)} · added {formatDateTime(doc.uploadedAt)}
        </small>
      </span>
      <span className="document-actions">
        {confirm ? (
          <span className="confirm-row" role="group" aria-label={`Confirm deleting ${doc.title}`}>
            Delete for good?
            <button type="button" className="danger" onClick={remove} disabled={busy}>
              Delete
            </button>
            <button type="button" className="link-button" onClick={() => setConfirm(false)}>
              Keep
            </button>
          </span>
        ) : (
          <>
            <button
              type="button"
              className="secondary"
              onClick={() => openDocument(doc.id).catch((e) => onError(e.message))}
            >
              Open ↗
            </button>
            <button
              type="button"
              className="link-button muted"
              onClick={() => setConfirm(true)}
              aria-label={`Delete ${doc.title}`}
            >
              Delete
            </button>
          </>
        )}
      </span>
    </li>
  );
}

/**
 * The student's documents: upload once, attach to any application's checklist.
 * `suggestions` are document names from their applications, offered as titles.
 */
export default function DocumentLocker({ documents, suggestions, onChange }) {
  const fileInput = useRef(null);
  const [title, setTitle] = useState("");
  const [file, setFile] = useState(null);
  const [state, setState] = useState({ busy: false, errors: {}, error: "", message: "" });

  const choose = (e) => {
    const chosen = e.target.files?.[0] ?? null;
    setFile(chosen);
    // Checked again by the server; this just saves a slow upload that would be refused.
    const errors = {};
    if (chosen && chosen.size > MAX_UPLOAD_BYTES) errors.file = "Files can be at most 5 MB.";
    else if (chosen && !/\.(pdf|jpe?g|png)$/i.test(chosen.name))
      errors.file = "Upload a PDF, JPG or PNG file.";
    setState({ busy: false, errors, error: "", message: "" });
  };

  const upload = async (e) => {
    e.preventDefault();
    if (!file) {
      setState({ ...state, errors: { file: "Choose a file to upload." } });
      return;
    }
    if (state.errors.file) return;
    setState({ busy: true, errors: {}, error: "", message: "" });
    const body = new FormData();
    body.append("file", file);
    if (title.trim()) body.append("title", title.trim());
    try {
      const saved = await apiRequest("/api/students/me/documents", { method: "POST", body });
      onChange([saved, ...documents]);
      setTitle("");
      setFile(null);
      if (fileInput.current) fileInput.current.value = "";
      setState({ busy: false, errors: {}, error: "", message: `Uploaded “${saved.title}”.` });
    } catch (error) {
      const { form, fields } = describeError(error);
      setState({ busy: false, errors: fields, error: fields.file ? "" : form, message: "" });
    }
  };

  const showError = (error) => setState({ ...state, error, message: "" });

  return (
    <div className="locker">
      <form className="panel upload-form" onSubmit={upload} noValidate>
        <h2>Add a document</h2>
        <p className="subcopy">
          Keep scans of your certificates here once, then tick them off for every application. PDF,
          JPG or PNG, up to 5 MB. Only you can open them.
        </p>
        <FormField
          label="What is it?"
          hint="e.g. Income certificate. Leave empty to use the file name."
          value={title}
          maxLength={120}
          list="document-names"
          onChange={(e) => setTitle(e.target.value)}
          error={state.errors.title}
        />
        <datalist id="document-names">
          {suggestions.map((name) => (
            <option value={name} key={name} />
          ))}
        </datalist>
        <FormField
          label="File"
          type="file"
          accept={ACCEPTED_FILES}
          ref={fileInput}
          onChange={choose}
          error={state.errors.file}
        />
        {state.error && (
          <p className="form-alert" role="alert">
            {state.error}
          </p>
        )}
        <div className="form-actions">
          <button type="submit" className="primary" disabled={state.busy}>
            {state.busy ? "Uploading…" : "Upload"}
          </button>
          <span role="status" className="form-note">
            {state.message}
          </span>
        </div>
      </form>

      <section className="panel">
        <h2>My Documents ({documents.length})</h2>
        {documents.length ? (
          <ul className="document-list">
            {documents.map((doc) => (
              <DocumentRow
                key={doc.id}
                doc={doc}
                onError={showError}
                onDeleted={(id) => {
                  onChange(documents.filter((d) => d.id !== id));
                  setState({ ...state, error: "", message: `Deleted “${doc.title}”.` });
                }}
              />
            ))}
          </ul>
        ) : (
          <p className="subcopy">No documents yet.</p>
        )}
      </section>
    </div>
  );
}
