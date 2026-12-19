"use client";

import Link from "next/link";
import { useParams, useSearchParams } from "next/navigation";
import { Suspense, useEffect, useState } from "react";
import AdminPage from "../../../components/AdminPage";
import ScholarshipForm from "../../../components/ScholarshipForm";
import { isAdmin } from "../../../lib/admin";
import { apiRequest } from "../../../lib/api";
import { useSession } from "../../../lib/session";

function EditScholarship() {
  const { id } = useParams();
  const created = useSearchParams().get("created");
  const { signedIn, user } = useSession();
  const admin = signedIn && isAdmin(user);
  const [data, setData] = useState({ key: null, scholarship: null, error: "" });
  const [busy, setBusy] = useState(false);
  const key = `${id}:${user?.id}`;
  const loading = admin && data.key !== key;

  useEffect(() => {
    if (!admin) return;
    let active = true;
    apiRequest(`/api/admin/scholarships/${id}`)
      .then((scholarship) => active && setData({ key, scholarship, error: "" }))
      .catch((error) => active && setData({ key, scholarship: null, error: error.message }));
    return () => {
      active = false;
    };
  }, [admin, id, key]);

  const s = data.scholarship;
  const setActive = async (makeActive) => {
    setBusy(true);
    try {
      const updated = await apiRequest(
        `/api/admin/scholarships/${id}/${makeActive ? "reopen" : "close"}`,
        { method: "POST" },
      );
      setData({ ...data, scholarship: updated, error: "" });
    } catch (error) {
      setData({ ...data, error: error.message });
    } finally {
      setBusy(false);
    }
  };

  return (
    <AdminPage
      active="Manage Scholarships"
      title={s ? s.title : "Edit scholarship"}
      intro={
        s &&
        `${s.active ? "Shown to students" : "Closed: hidden from students"} · tracked by ${s.trackedBy} student${s.trackedBy === 1 ? "" : "s"}`
      }
      actions={
        s && (
          <span className="heading-actions">
            {s.active && (
              <Link href={`/scholarships/${s.slug}`} className="secondary" target="_blank">
                View as a student ↗
              </Link>
            )}
            <button
              type="button"
              className={s.active ? "secondary" : "primary"}
              disabled={busy}
              onClick={() => setActive(!s.active)}
            >
              {s.active ? "Close (hide from students)" : "Reopen"}
            </button>
          </span>
        )
      }
    >
      <p>
        <Link href="/admin/scholarships">← All scholarships</Link>
      </p>
      {created && s && (
        <p className="form-alert info" role="status">
          Added. Students can now find it.
        </p>
      )}
      {data.error && (
        <p className="form-alert" role="alert">
          {data.error}
        </p>
      )}
      {loading ? (
        <p className="subcopy">Loading…</p>
      ) : (
        s && (
          <ScholarshipForm
            key={s.id}
            initial={s}
            onSaved={(saved) => setData({ ...data, scholarship: saved })}
          />
        )
      )}
    </AdminPage>
  );
}

export default function EditScholarshipPage() {
  return (
    <Suspense>
      <EditScholarship />
    </Suspense>
  );
}
