"use client";

import Image from "next/image";
import banner from "../../public/assets/explore-banner.jpeg";
import { usePathname, useRouter, useSearchParams } from "next/navigation";
import Link from "next/link";
import { Suspense, useEffect, useRef, useState } from "react";
import Portal from "../components/Portal";
import ScholarshipCard from "../components/ScholarshipCard";
import { apiRequest } from "../lib/api";
import { INDIAN_STATES, UNION_TERRITORIES } from "../lib/indianStates";
import { CATEGORIES, EDUCATION_LEVELS, PROVIDER_TYPES, SORTS } from "../lib/labels";
import { useSession } from "../lib/session";

const FILTERS = [
  "q",
  "level",
  "category",
  "state",
  "providerType",
  "openOnly",
  "eligibleOnly",
  "sort",
];
const MATCH_SORT = ["MATCH", "Best match for me"];

function Filter({ label, value, onChange, options, any }) {
  return (
    <label>
      {label}
      <select value={value} onChange={(e) => onChange(e.target.value)}>
        {any && <option value="">{any}</option>}
        {options.map(([code, text]) => (
          <option value={code} key={code}>
            {text}
          </option>
        ))}
      </select>
    </label>
  );
}

function ScholarshipList() {
  const router = useRouter();
  const pathname = usePathname();
  const params = useSearchParams();
  const { ready, signedIn } = useSession();
  // A signed-in student gets their match on every card, so refetch when that changes.
  const query = `${params}|${signedIn}`;
  const [text, setText] = useState(params.get("q") ?? "");
  // True only between a keystroke and the search it triggers, so Back/Forward never re-applies old text.
  const typed = useRef(false);
  const [result, setResult] = useState({ query: null, items: [], error: "" });
  const loading = !ready || result.query !== query;

  const setFilter = (name, value) => {
    const next = new URLSearchParams(params);
    if (value) next.set(name, value);
    else next.delete(name);
    router.replace(next.size ? `${pathname}?${next}` : pathname, { scroll: false });
  };

  // Search as the student types, a moment after they stop.
  useEffect(() => {
    if (!typed.current || text.trim() === (params.get("q") ?? "")) return;
    const timer = setTimeout(() => {
      typed.current = false;
      setFilter("q", text.trim());
    }, 350);
    return () => clearTimeout(timer);
  });

  useEffect(() => {
    if (!ready) return;
    let active = true;
    const api = new URLSearchParams();
    for (const name of FILTERS) if (params.get(name)) api.set(name, params.get(name));
    apiRequest(`/api/scholarships${api.size ? `?${api}` : ""}`)
      .then((items) => active && setResult({ query, items, error: "" }))
      .catch((error) => active && setResult({ query, items: [], error: error.message }));
    return () => {
      active = false;
    };
  }, [query, params, ready]);

  const filtered = FILTERS.some((name) => name !== "sort" && params.get(name));

  return (
    <>
      <section className="hero-banner">
        <Image src={banner} alt="" preload sizes="(max-width: 760px) 100vw, 80vw" />
        <div className="hero-content">
          <h1>Explore Scholarships</h1>
          <p>
            Central, state and private scholarships for 2026-27, each checked against its official
            source.
          </p>
          <form
            className="landing-search"
            role="search"
            onSubmit={(e) => {
              e.preventDefault();
              typed.current = false;
              setFilter("q", text.trim());
            }}
          >
            <span aria-hidden="true">⌕</span>
            <input
              type="search"
              aria-label="Search scholarships"
              value={text}
              onChange={(e) => {
                typed.current = true;
                setText(e.target.value);
              }}
              placeholder="Search by name, provider or keyword, e.g. AICTE, girls, PhD"
            />
            <button type="submit">Search</button>
          </form>
        </div>
      </section>
      {result.error && (
        <p className="form-alert" role="alert">
          {result.error}
        </p>
      )}
      <div className="filters-layout">
        <section aria-busy={loading}>
          <div className="section-head">
            <h2 aria-live="polite">
              {loading
                ? "Loading scholarships…"
                : `${result.items.length} scholarship${result.items.length === 1 ? "" : "s"}`}
            </h2>
          </div>
          {!loading && result.items.length > 0 && (
            <div className="scholar-grid">
              {result.items.map((s) => (
                <ScholarshipCard scholarship={s} key={s.id} />
              ))}
            </div>
          )}
          {!loading && !result.items.length && !result.error && (
            <div className="empty">
              <h2>No scholarships match</h2>
              <p>Try a shorter search or remove a filter.</p>
            </div>
          )}
        </section>
        <aside className="filter-card panel" aria-label="Filters">
          <h3>⌕ Filter Scholarships</h3>
          <Filter
            label="Sort by"
            value={params.get("sort") ?? "DEADLINE"}
            onChange={(v) => setFilter("sort", v === "DEADLINE" ? "" : v)}
            options={signedIn ? [MATCH_SORT, ...SORTS] : SORTS}
          />
          {signedIn ? (
            <label className="check-row">
              <input
                type="checkbox"
                checked={params.get("eligibleOnly") === "true"}
                onChange={(e) => setFilter("eligibleOnly", e.target.checked ? "true" : "")}
              />
              Only ones I qualify for
            </label>
          ) : (
            <p className="form-note">
              <Link
                href={`/login?next=${encodeURIComponent(params.size ? `${pathname}?${params}` : pathname)}`}
              >
                Log in
              </Link>{" "}
              to see which scholarships you qualify for.
            </p>
          )}
          <label className="check-row">
            <input
              type="checkbox"
              checked={params.get("openOnly") === "true"}
              onChange={(e) => setFilter("openOnly", e.target.checked ? "true" : "")}
            />
            Open for applications now
          </label>
          <Filter
            label="Studying"
            value={params.get("level") ?? ""}
            onChange={(v) => setFilter("level", v)}
            options={EDUCATION_LEVELS}
            any="Any level"
          />
          <Filter
            label="Category"
            value={params.get("category") ?? ""}
            onChange={(v) => setFilter("category", v)}
            options={CATEGORIES}
            any="Any category"
          />
          <Filter
            label="Domicile state"
            value={params.get("state") ?? ""}
            onChange={(v) => setFilter("state", v)}
            options={[...INDIAN_STATES, ...UNION_TERRITORIES].sort().map((s) => [s, s])}
            any="Any state"
          />
          <Filter
            label="Offered by"
            value={params.get("providerType") ?? ""}
            onChange={(v) => setFilter("providerType", v)}
            options={PROVIDER_TYPES}
            any="Anyone"
          />
          <p className="form-note">
            Level, category and state show scholarships open to that group, including those open to
            everyone.
          </p>
          {filtered && (
            <button
              type="button"
              className="secondary"
              onClick={() => {
                setText("");
                router.replace(pathname, { scroll: false });
              }}
            >
              Clear filters
            </button>
          )}
        </aside>
      </div>
    </>
  );
}

export default function Scholarships() {
  return (
    <Portal active="Find Scholarships">
      <div className="page">
        <Suspense fallback={<p className="subcopy">Loading scholarships…</p>}>
          <ScholarshipList />
        </Suspense>
      </div>
    </Portal>
  );
}
