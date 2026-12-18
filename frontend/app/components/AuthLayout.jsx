import Link from "next/link";

/** Picture on the left, form on the right; stacks on small screens (see .auth in globals.css). */
export default function AuthLayout({ image, headline, children }) {
  return (
    <main className="auth">
      <section className="auth-art" aria-hidden="true">
        <img src={image} alt="" />
        <div className="portal-brand">
          <span>🎓</span>
          <b>
            ScholarMate<small>Learn Today, Lead Tomorrow</small>
          </b>
        </div>
        <h1>{headline}</h1>
      </section>
      <section className="auth-panel">
        <div className="auth-form">
          <Link href="/home" className="auth-back">
            ← Back to home
          </Link>
          {children}
        </div>
      </section>
    </main>
  );
}
