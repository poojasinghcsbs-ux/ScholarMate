"use client";
import Portal, { useStudent } from "../components/Portal";
import { useEffect, useState } from "react";
import { apiRequest } from "../lib/api";

export default function Settings() {
  const { student, signedIn } = useStudent();
  const [name, setName] = useState("");
  const [email, setEmail] = useState("");
  const [saved, setSaved] = useState(false);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState("");
  useEffect(() => {
    setName(student.fullName || "");
    setEmail(student.email || "");
  }, [student]);
  const save = async () => {
    setSaving(true);
    setError("");
    setSaved(false);
    const body = {
      fullName: name,
      email,
      course: student.course || null,
      college: student.institution || null,
      educationLevel: student.education || null,
      academicMarks: student.grade ? Number(student.grade) : null,
      familyIncome: student.familyIncome ? Number(student.familyIncome) : null,
      category: student.category || null,
      state: student.state || student.domicile || null,
    };
    try {
      let data;
      try {
        data = await apiRequest("/api/students/profile/me", {
          method: "PUT",
          body: JSON.stringify(body),
        });
      } catch (updateError) {
        if (updateError.status !== 404) throw updateError;
        data = await apiRequest("/api/students/profile", {
          method: "POST",
          body: JSON.stringify(body),
        });
      }
      localStorage.setItem(
        "scholarMateProfile",
        JSON.stringify({ ...student, fullName: data.fullName, email: data.email }),
      );
      setSaved(true);
    } catch (saveError) {
      setError(saveError.message);
    } finally {
      setSaving(false);
      setTimeout(() => setSaved(false), 2200);
    }
  };
  return (
    <Portal active="Settings">
      <div className="page">
        <h1 className="page-title">Settings</h1>
        <p className="subcopy">Manage your account and notification preferences.</p>
        {!signedIn ? (
          <section className="empty">
            <h2>Log in to manage settings</h2>
            <p>Account preferences are available only after login.</p>
          </section>
        ) : (
          <section className="settings-layout">
            <aside className="settings-menu panel">
              <button className="active">♙ Account</button>
              <button>♧ Notifications</button>
              <button>⚙ Preferences</button>
            </aside>
            <section className="settings-panel panel">
              <h2>Account Details</h2>
              <label className="field">
                Full name
                <input value={name} onChange={(e) => setName(e.target.value)} />
              </label>
              <label className="field">
                Email address
                <input type="email" value={email} disabled />
              </label>
              <h2>Notification Preferences</h2>
              <p className="subcopy">
                Deadline reminders, scholarship matches and application updates are currently set to
                on.
              </p>
              <button className="primary" onClick={save} disabled={saving}>
                {saving ? "Saving..." : "Save Changes →"}
              </button>
              {saved && <p className="form-note">Settings saved.</p>}
              {error && (
                <p className="form-note" role="alert">
                  {error}
                </p>
              )}
            </section>
          </section>
        )}
      </div>
    </Portal>
  );
}
