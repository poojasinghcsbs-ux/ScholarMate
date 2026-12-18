"use client";

import { useRouter, useSearchParams } from "next/navigation";
import { Suspense, useEffect, useState } from "react";
import Portal from "../components/Portal";
import { FormField } from "../components/FormField";
import { apiRequest } from "../lib/api";
import { describeError } from "../lib/formErrors";
import { INDIAN_STATES, UNION_TERRITORIES } from "../lib/indianStates";
import { saveProfileCopy, updateSessionUser, useSession } from "../lib/session";

const STEPS = [
  {
    title: "Personal Information",
    intro: "Who you are and where you live. Many scholarships are only for one state.",
    fields: ["fullName", "email", "gender", "domicileState"],
  },
  {
    title: "Academic Details",
    intro: "Your current course and your past marks.",
    fields: [
      "educationLevel",
      "course",
      "institution",
      "yearOfStudy",
      "cgpa",
      "class10Percentage",
      "class12Percentage",
    ],
  },
  {
    title: "Eligibility Details",
    intro:
      "Most government scholarships depend on category and family income. These details are only used to match you with scholarships.",
    fields: ["category", "annualFamilyIncome", "bpl", "hasDisability", "minority"],
  },
];

const EMPTY = {
  fullName: "",
  email: "",
  gender: "",
  domicileState: "",
  educationLevel: "",
  course: "",
  institution: "",
  yearOfStudy: "",
  cgpa: "",
  class10Percentage: "",
  class12Percentage: "",
  category: "",
  annualFamilyIncome: "",
  bpl: "",
  hasDisability: "",
  minority: "",
};

// API response → form values (selects and inputs hold strings).
function toForm(data) {
  const form = { ...EMPTY };
  for (const key of Object.keys(EMPTY)) {
    const value = data[key];
    form[key] = value === null || value === undefined ? "" : String(value);
  }
  return form;
}

// Form values → API request. Empty means "not given" (null).
function toRequest(form) {
  const text = (v) => (v.trim() ? v.trim() : null);
  const number = (v) => (v.trim() === "" ? null : Number(v));
  const yesNo = (v) => (v === "" ? null : v === "true");
  return {
    fullName: form.fullName.trim(),
    gender: form.gender || null,
    domicileState: form.domicileState || null,
    educationLevel: form.educationLevel || null,
    course: text(form.course),
    institution: text(form.institution),
    yearOfStudy: number(form.yearOfStudy),
    cgpa: number(form.cgpa),
    class10Percentage: number(form.class10Percentage),
    class12Percentage: number(form.class12Percentage),
    category: form.category || null,
    annualFamilyIncome: number(form.annualFamilyIncome),
    bpl: yesNo(form.bpl),
    hasDisability: yesNo(form.hasDisability),
    minority: yesNo(form.minority),
  };
}

// The shape older pages (dashboard, matches, settings) still read from the browser.
function legacyCopy(data) {
  return {
    fullName: data.fullName,
    email: data.email,
    state: data.domicileState || "",
    domicile: data.domicileState || "",
    education: data.educationLevel || "",
    course: data.course || "",
    institution: data.institution || "",
    grade: String(data.cgpa ?? data.class12Percentage ?? ""),
    familyIncome: String(data.annualFamilyIncome ?? ""),
    category: data.category || "",
  };
}

function rupees(value) {
  const n = Number(value);
  return value !== "" && Number.isFinite(n) && n >= 0 ? `₹${n.toLocaleString("en-IN")} a year` : "";
}

function ProfileForm() {
  const router = useRouter();
  const params = useSearchParams();
  const { ready, signedIn } = useSession();
  const [form, setForm] = useState(EMPTY);
  const [progress, setProgress] = useState({ completed: 0, total: 13 });
  const [step, setStep] = useState(0);
  const [errors, setErrors] = useState({});
  const [message, setMessage] = useState("");
  const [saved, setSaved] = useState("");
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);

  useEffect(() => {
    if (!ready) return;
    if (!signedIn) {
      router.replace("/login?next=/profile");
      return;
    }
    let active = true;
    apiRequest("/api/students/me/profile")
      .then((data) => {
        if (!active) return;
        setForm(toForm(data));
        setProgress({ completed: data.completedFields, total: data.totalFields });
        saveProfileCopy(legacyCopy(data));
      })
      .catch((error) => active && setMessage(error.message))
      .finally(() => active && setLoading(false));
    return () => {
      active = false;
    };
  }, [ready, signedIn, router]);

  const update = (event) => {
    setForm({ ...form, [event.target.name]: event.target.value });
    setErrors({ ...errors, [event.target.name]: undefined });
    setSaved("");
  };

  const save = async (event) => {
    event.preventDefault();
    if (!form.fullName.trim()) {
      setErrors({ fullName: "Enter your full name" });
      setStep(0);
      return;
    }
    setSaving(true);
    setMessage("");
    setSaved("");
    try {
      const data = await apiRequest("/api/students/me/profile", {
        method: "PUT",
        body: JSON.stringify(toRequest(form)),
      });
      setForm(toForm(data));
      setProgress({ completed: data.completedFields, total: data.totalFields });
      setErrors({});
      saveProfileCopy(legacyCopy(data));
      updateSessionUser({ fullName: data.fullName });
      if (step < STEPS.length - 1) {
        setStep(step + 1);
        setSaved("Saved. Now the next part.");
      } else {
        setSaved("Profile saved.");
      }
    } catch (error) {
      const { form: formMessage, fields } = describeError(error);
      setErrors(fields);
      setMessage(formMessage);
      // Show the first part of the form that has a problem.
      const firstBad = STEPS.findIndex((s) => s.fields.some((f) => fields[f]));
      if (firstBad >= 0) setStep(firstBad);
    } finally {
      setSaving(false);
    }
  };

  const field = (name, label, props = {}) => (
    <FormField
      label={label}
      name={name}
      value={form[name]}
      onChange={update}
      error={errors[name]}
      {...props}
    />
  );

  const select = (name, label, options, props = {}) =>
    field(name, label, {
      as: "select",
      children: [
        <option value="" key="">
          Not specified
        </option>,
        ...options.map(([value, text]) => (
          <option value={value} key={value}>
            {text}
          </option>
        )),
      ],
      ...props,
    });

  const yesNo = [
    ["true", "Yes"],
    ["false", "No"],
  ];

  const stepFields = [
    <>
      {field("fullName", "Full name", { autoComplete: "name", maxLength: 100, required: true })}
      {field("email", "Email address", {
        readOnly: true,
        hint: "This is your login email. It can't be changed here.",
      })}
      {select("gender", "Gender", [
        ["FEMALE", "Female"],
        ["MALE", "Male"],
        ["OTHER", "Other"],
      ])}
      {field("domicileState", "Domicile state", {
        as: "select",
        hint: "The state on your domicile certificate.",
        children: [
          <option value="" key="">
            Not specified
          </option>,
          <optgroup label="States" key="states">
            {INDIAN_STATES.map((s) => (
              <option key={s}>{s}</option>
            ))}
          </optgroup>,
          <optgroup label="Union territories" key="uts">
            {UNION_TERRITORIES.map((s) => (
              <option key={s}>{s}</option>
            ))}
          </optgroup>,
        ],
      })}
    </>,
    <>
      {select("educationLevel", "Currently studying", [
        ["CLASS_11_12", "Class 11 or 12"],
        ["DIPLOMA", "Diploma / Polytechnic"],
        ["UNDERGRADUATE", "Undergraduate (B.A., B.Sc., B.Tech, …)"],
        ["POSTGRADUATE", "Postgraduate (M.A., M.Sc., M.Tech, MBA, …)"],
        ["DOCTORATE", "PhD"],
      ])}
      {field("course", "Course / specialisation", {
        maxLength: 120,
        placeholder: "e.g. B.Tech Computer Science",
      })}
      {field("institution", "Institute / university", {
        maxLength: 200,
        placeholder: "e.g. Delhi University",
      })}
      {select(
        "yearOfStudy",
        "Year of study",
        [1, 2, 3, 4, 5, 6].map((y) => [String(y), `Year ${y}`]),
      )}
      {field("cgpa", "Current CGPA (out of 10)", {
        type: "number",
        inputMode: "decimal",
        min: 0,
        max: 10,
        step: 0.01,
        placeholder: "e.g. 8.2",
        hint: "Leave empty if your college gives percentages, or if you are in your first term.",
      })}
      {field("class10Percentage", "Class 10 percentage", {
        type: "number",
        inputMode: "decimal",
        min: 0,
        max: 100,
        step: 0.01,
        placeholder: "e.g. 86.4",
      })}
      {field("class12Percentage", "Class 12 percentage", {
        type: "number",
        inputMode: "decimal",
        min: 0,
        max: 100,
        step: 0.01,
        placeholder: "e.g. 78",
      })}
    </>,
    <>
      {select("category", "Category", [
        ["GENERAL", "General"],
        ["EWS", "EWS"],
        ["OBC", "OBC"],
        ["SC", "SC"],
        ["ST", "ST"],
      ])}
      {field("annualFamilyIncome", "Annual family income (₹)", {
        type: "number",
        inputMode: "numeric",
        min: 0,
        step: 1,
        placeholder: "e.g. 250000",
        hint:
          rupees(form.annualFamilyIncome) ||
          "Total yearly income of your family, as on your income certificate.",
      })}
      {select("bpl", "Family has a BPL (Below Poverty Line) card", yesNo)}
      {select("hasDisability", "Person with disability (40% or more)", yesNo)}
      {select("minority", "From a notified minority community", yesNo, {
        hint: "Muslim, Christian, Sikh, Buddhist, Jain or Parsi.",
      })}
    </>,
  ];

  const percent = Math.round((progress.completed / progress.total) * 100);
  const current = STEPS[step];

  if (!ready || !signedIn || loading) {
    return <p className="subcopy">Loading your profile…</p>;
  }

  return (
    <>
      {params.get("welcome") && progress.completed === 0 && (
        <p className="form-alert info" role="status">
          Your account is ready. Fill in your profile so we can find scholarships you qualify for.
        </p>
      )}
      <div className="profile-layout">
        <section className="profile-card panel">
          <div className="tabbar" role="tablist" aria-label="Profile sections">
            {STEPS.map((s, i) => (
              <button
                type="button"
                role="tab"
                aria-selected={step === i}
                className={step === i ? "active" : ""}
                onClick={() => {
                  setStep(i);
                  setSaved("");
                }}
                key={s.title}
              >
                {i + 1}. {s.title}
              </button>
            ))}
          </div>
          <form onSubmit={save} noValidate>
            <h2>{current.title}</h2>
            <p className="subcopy">{current.intro}</p>
            <div className="profile-form">{stepFields[step]}</div>
            {message && (
              <p className="form-alert" role="alert">
                {message}
              </p>
            )}
            <div className="profile-actions">
              {step > 0 && (
                <button type="button" className="secondary" onClick={() => setStep(step - 1)}>
                  ← Back
                </button>
              )}
              <button className="primary" type="submit" disabled={saving}>
                {saving
                  ? "Saving…"
                  : step < STEPS.length - 1
                    ? "Save & Continue →"
                    : "Save Profile"}
              </button>
              {saved && (
                <span className="save-note" role="status">
                  ✓ {saved}
                </span>
              )}
            </div>
          </form>
        </section>
        <aside className="profile-progress panel">
          <h2>Profile Completion</h2>
          <b>{percent}%</b>
          <div
            className="progress-bar"
            role="progressbar"
            aria-valuenow={percent}
            aria-valuemin={0}
            aria-valuemax={100}
            aria-label="Profile completion"
          >
            <span style={{ width: `${percent}%` }} />
          </div>
          <p className="subcopy">
            {progress.completed} of {progress.total} details filled in.{" "}
            {progress.completed === progress.total
              ? "Your profile is ready for eligibility checks."
              : "Each detail you add lets us check more scholarship rules for you."}
          </p>
        </aside>
      </div>
    </>
  );
}

export default function Profile() {
  return (
    <Portal active="My Profile">
      <div className="page">
        <div className="heading-row">
          <div>
            <p className="crumb">Dashboard › My Profile</p>
            <h1 className="page-title">My Profile</h1>
            <p className="subcopy">
              Your personal, academic and eligibility details, used to match you with scholarships.
            </p>
          </div>
        </div>
        <Suspense fallback={<p className="subcopy">Loading your profile…</p>}>
          <ProfileForm />
        </Suspense>
      </div>
    </Portal>
  );
}
