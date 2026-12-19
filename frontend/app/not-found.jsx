import Link from "next/link";

/** Shown for any address that isn't a page of the app. */
export default function NotFound() {
  return (
    <main className="auth-panel" id="main" style={{ minHeight: "100vh" }}>
      <title>Page not found · ScholarMate</title>
      <div className="empty">
        <h1>Page not found</h1>
        <p>This page doesn&apos;t exist or has moved.</p>
        <Link className="primary" href="/home">
          Go to the home page
        </Link>
      </div>
    </main>
  );
}
