"use client";

import { useRouter } from "next/navigation";
import { useState } from "react";

/** The search box on the home page: opens Find Scholarships with what was typed. */
export default function HomeSearch() {
  const router = useRouter();
  const [text, setText] = useState("");
  const submit = (event) => {
    event.preventDefault();
    const q = text.trim();
    router.push(q ? `/scholarships?q=${encodeURIComponent(q)}` : "/scholarships");
  };
  return (
    <form className="landing-search" role="search" onSubmit={submit}>
      <span aria-hidden="true">⌕</span>
      <label htmlFor="home-search" className="visually-hidden">
        Search scholarships
      </label>
      <input
        id="home-search"
        type="search"
        value={text}
        onChange={(e) => setText(e.target.value)}
        placeholder="Search scholarships (e.g. engineering, UG, government...)"
      />
      <button type="submit">Search</button>
    </form>
  );
}
