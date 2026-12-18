"use client";

import { useEffect, useState } from "react";
import Portal, { useStudent } from "../components/Portal";
import { apiRequest } from "../lib/api";
import { profileComplete } from "../lib/scholarships";

const initial = {
  fullName: "",
  email: "",
  phone: "",
  state: "",
  education: "",
  course: "",
  institution: "",
  grade: "",
  familyIncome: "",
  domicile: "",
  scholarshipType: "",
  careerInterest: "",
};

export default function Profile() {
  const { student } = useStudent();
  const [profile, setProfile] = useState(initial);
  const [tab, setTab] = useState("Personal Information");
  const [saved, setSaved] = useState(false);
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState("");

  useEffect(() => {
    setProfile((p) => ({ ...p, ...student }));
    apiRequest("/api/auth/me")
      .then((current) =>
        setProfile((p) => ({ ...p, fullName: current.fullName, email: current.email })),
      )
      .catch(() => {});
    apiRequest("/api/students/profile/me")
      .then((data) =>
        setProfile((p) => ({
          ...p,
          fullName: data.fullName || p.fullName,
          email: data.email || p.email,
          state: data.state || "",
          education: data.educationLevel || "",
          course: data.course || "",
          institution: data.college || "",
          grade: data.academicMarks?.toString() || "",
          familyIncome: data.familyIncome?.toString() || "",
          category: data.category || "",
        })),
      )
      .catch(() => {})
      .finally(() => setLoading(false));
  }, [student]);

  const update = (event) => setProfile({ ...profile, [event.target.name]: event.target.value });

  const save = async (event) => {
    event.preventDefault();
    setSaving(true);
    setError("");
    setSaved(false);
    const body = {
      fullName: profile.fullName,
      email: profile.email,
      course: profile.course,
      college: profile.institution,
      educationLevel: profile.education,
      academicMarks: profile.grade ? Number(profile.grade) : null,
      familyIncome: profile.familyIncome ? Number(profile.familyIncome) : null,
      category: profile.category,
      state: profile.state || profile.domicile,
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
        JSON.stringify({
          ...profile,
          fullName: data.fullName,
          email: data.email,
          course: data.course || "",
          education: data.educationLevel || "",
          institution: data.college || "",
          grade: data.academicMarks?.toString() || "",
          familyIncome: data.familyIncome?.toString() || "",
          category: data.category || "",
          state: data.state || "",
        }),
      );
      setSaved(true);
    } catch (saveError) {
      setError(saveError.message);
    } finally {
      setSaving(false);
      setTimeout(() => setSaved(false), 2200);
    }
  };

  const fields =
    tab === "Personal Information"
      ? [
          ["fullName", "Full name"],
          ["email", "Email address"],
          ["phone", "Phone number"],
          ["state", "State"],
        ]
      : tab === "Academic Details"
        ? [
            ["education", "Current education"],
            ["course", "Course / specialisation"],
            ["institution", "Institute / university"],
            ["grade", "Last exam percentage / CGPA"],
          ]
        : tab === "Eligibility Details"
          ? [
              ["familyIncome", "Annual family income"],
              ["domicile", "Domicile state"],
              ["category", "Category"],
            ]
          : [
              ["scholarshipType", "Scholarship type preference"],
              ["careerInterest", "Career interest / field"],
            ];
  const percent = Math.round(
    (Object.values(profile).filter(Boolean).length / Object.keys(initial).length) * 100,
  );

  return (
    <Portal active="My Profile">
      <div className="page">
        <div className="heading-row">
          <div>
            <p className="crumb">Dashboard › My Profile</p>
            <h1 className="page-title">My Profile</h1>
            <p className="subcopy">
              Manage your personal, academic and eligibility information for better matches.
            </p>
          </div>
        </div>
        {loading ? (
          <p className="subcopy">Loading profile...</p>
        ) : (
          <div className="profile-layout">
            <section className="profile-card panel">
              <div className="tabbar">
                {[
                  "Personal Information",
                  "Academic Details",
                  "Eligibility Details",
                  "Preferences",
                ].map((t) => (
                  <button
                    type="button"
                    className={tab === t ? "active" : ""}
                    onClick={() => setTab(t)}
                    key={t}
                  >
                    {t}
                  </button>
                ))}
              </div>
              <form onSubmit={save}>
                <h2>{tab}</h2>
                <p className="subcopy">
                  Add accurate details to receive relevant scholarship recommendations.
                </p>
                <div className="profile-form">
                  {fields.map(([name, label]) => (
                    <label className="field" key={name}>
                      {label}
                      <input
                        name={name}
                        value={profile[name] || ""}
                        onChange={update}
                        placeholder={`Enter ${label.toLowerCase()}`}
                      />
                    </label>
                  ))}
                </div>
                <button className="primary" type="submit" disabled={saving}>
                  {saving ? "Saving..." : "Save & Continue →"}
                </button>
                {saved && (
                  <p className="form-note" role="status">
                    Profile saved successfully.
                  </p>
                )}{" "}
                {error && (
                  <p className="form-note" role="alert">
                    {error}
                  </p>
                )}
              </form>
            </section>
            <aside className="profile-progress panel">
              <h2>Profile Completion</h2>
              <b>{percent}%</b>
              <div className="progress-bar">
                <span style={{ width: `${percent}%` }} />
              </div>
              <p className="subcopy">
                {profileComplete(profile)
                  ? "Your profile is ready for eligibility checks."
                  : "Complete academic and eligibility details to see your scholarship match percentage."}
              </p>
            </aside>
          </div>
        )}
      </div>
    </Portal>
  );
}
