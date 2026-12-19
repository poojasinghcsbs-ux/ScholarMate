"use client";

import Link from "next/link";
import { useEffect, useState } from "react";
import AdminPage from "../components/AdminPage";
import BarList from "../components/BarList";
import { downloadCsv, isAdmin } from "../lib/admin";
import { apiRequest } from "../lib/api";
import { CATEGORIES, EDUCATION_LEVELS, label } from "../lib/labels";
import { useSession } from "../lib/session";

const EXPORTS = [
  ["students", "Students", "One row per student: course, category, state, profile progress."],
  ["applications", "Applications", "Every tracked application with its status and dates."],
  ["scholarships", "Scholarships", "Every scholarship with dates, rules and how many track it."],
];

const rupees = (n) => `₹${n.toLocaleString("en-IN")}`;

export default function AdminOverview() {
  const { signedIn, user } = useSession();
  const admin = signedIn && isAdmin(user);
  const [data, setData] = useState({ user: null, stats: null, error: "" });
  const [download, setDownload] = useState({ busy: "", error: "" });
  const loading = admin && data.user !== user;

  useEffect(() => {
    if (!admin) return;
    let active = true;
    apiRequest("/api/admin/analytics")
      .then((stats) => active && setData({ user, stats, error: "" }))
      .catch((error) => active && setData({ user, stats: null, error: error.message }));
    return () => {
      active = false;
    };
  }, [admin, user]);

  const exportCsv = async (name) => {
    setDownload({ busy: name, error: "" });
    try {
      await downloadCsv(name);
      setDownload({ busy: "", error: "" });
    } catch (error) {
      setDownload({ busy: "", error: error.message });
    }
  };

  const s = data.stats;
  return (
    <AdminPage
      active="Overview"
      title="Admin Overview"
      intro="How students are using ScholarMate. Counts only: no names or contact details."
      actions={
        <Link href="/admin/scholarships/new" className="primary">
          Add a scholarship
        </Link>
      }
    >
      {loading ? (
        <p className="subcopy">Loading numbers…</p>
      ) : data.error ? (
        <p className="form-alert" role="alert">
          {data.error}
        </p>
      ) : (
        s && (
          <>
            <div className="stats-grid admin-stats">
              <div className="stat-card">
                <b>{s.students.total.toLocaleString("en-IN")}</b>
                <span>Students · {s.students.joinedLast30Days} joined in the last 30 days</span>
              </div>
              <div className="stat-card">
                <b>{s.students.averageCompletionPercent}%</b>
                <span>Average profile filled in · {s.students.completeProfiles} complete</span>
              </div>
              <div className="stat-card">
                <b>{s.applications.total.toLocaleString("en-IN")}</b>
                <span>Applications tracked</span>
              </div>
              <div className="stat-card">
                <b>
                  {s.applications.awardRatePercent === null
                    ? "–"
                    : `${s.applications.awardRatePercent}%`}
                </b>
                <span>
                  Award rate
                  {s.applications.awardRatePercent === null
                    ? " · no results yet"
                    : " · of applications with a result"}
                </span>
              </div>
              <div className="stat-card">
                <b>{rupees(s.applications.amountAwardedPerYear)}</b>
                <span>Awarded a year, as the scholarships list it</span>
              </div>
              <div className="stat-card">
                <b>{s.scholarships.openNow}</b>
                <span>
                  Open now of {s.scholarships.active} shown · {s.scholarships.closingIn30Days}{" "}
                  closing in 30 days
                </span>
              </div>
            </div>

            <div className="admin-charts">
              <BarList title="Applications by status" items={s.applications.byStatus} />
              <BarList title="Profile progress" items={s.students.profileCompletion} />
              <BarList
                title="Students by category"
                items={s.students.byCategory}
                format={(code) => label(CATEGORIES, code)}
              />
              <BarList
                title="Students by course level"
                items={s.students.byEducationLevel}
                format={(code) => label(EDUCATION_LEVELS, code)}
              />
              <BarList title="Students by state" items={s.students.byState} />
              <BarList
                title="Most tracked scholarships"
                items={s.applications.mostTracked}
                empty="No applications tracked yet."
              />
            </div>

            <section className="panel exports">
              <h2>Download as CSV</h2>
              <p className="subcopy">
                Students appear only by an internal number: no names, emails or phone numbers. Text
                that looks like a spreadsheet formula is saved as plain text.
              </p>
              {download.error && (
                <p className="form-alert" role="alert">
                  {download.error}
                </p>
              )}
              <ul>
                {EXPORTS.map(([name, title, hint]) => (
                  <li key={name}>
                    <span>
                      <b>{title}</b>
                      <small>{hint}</small>
                    </span>
                    <button
                      type="button"
                      className="secondary"
                      onClick={() => exportCsv(name)}
                      disabled={download.busy !== ""}
                    >
                      {download.busy === name ? "Preparing…" : "Download"}
                    </button>
                  </li>
                ))}
              </ul>
            </section>
          </>
        )
      )}
    </AdminPage>
  );
}
