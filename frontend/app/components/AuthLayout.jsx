import Image from "next/image";
import Link from "next/link";

/** Picture on the left, form on the right; stacks on small screens (see .auth in globals.css). */
export default function AuthLayout({ image, headline, title, children }) {
  return (
    <main className="auth" id="main">
      <title>{`${title} · ScholarMate`}</title>
      <section className="auth-art" aria-hidden="true">
        <Image src={image} alt="" preload sizes="50vw" />
        <div className="portal-brand">
          <span aria-hidden="true">🎓</span>
          <b>
            ScholarMate<small>Learn Today, Lead Tomorrow</small>
          </b>
        </div>
        {/* The form has the page heading; this is decoration. */}
        <p className="auth-headline">{headline}</p>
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
