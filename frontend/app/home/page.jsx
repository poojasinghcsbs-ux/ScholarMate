import Image from "next/image";
import Link from "next/link";
import HomeSearch from "../components/HomeSearch";
import hero from "../../public/assets/home-hero.jpeg";

export default function Home() {
  return (
    <main className="home" id="main">
      <title>ScholarMate · Find scholarships that match you</title>
      <nav className="home-nav">
        <Link className="portal-brand" href="/home">
          <span aria-hidden="true">🎓</span>
          <b>
            ScholarMate<small>Learn Today, Lead Tomorrow</small>
          </b>
        </Link>
        <a href="#how">How It Works</a>
        <a href="#about">About</a>
        <Link href="/login">Login</Link>
        <Link className="nav-cta" href="/signup">
          Sign Up
        </Link>
      </nav>
      <section className="landing-hero">
        <Image src={hero} alt="Student on campus" preload sizes="(max-width: 760px) 100vw, 50vw" />
        <div className="landing-copy">
          <small>EMPOWERING STUDENTS, ENABLING FUTURES</small>
          <h1>Find Scholarships That Match Your Dreams</h1>
          <p>Discover, apply and manage scholarship opportunities — all in one place.</p>
          <HomeSearch />
        </div>
      </section>
      <section className="how" id="how">
        <small>A SIMPLE JOURNEY TO BIG OPPORTUNITIES</small>
        <h2>How It Works</h2>
        <div className="steps">
          <article>
            <i aria-hidden="true">♙</i>
            <h3>Create Your Profile</h3>
            <p>Tell us about your academic background and interests.</p>
          </article>
          <article>
            <i aria-hidden="true">⌕</i>
            <h3>Get Matched</h3>
            <p>Find scholarships that suit your journey.</p>
          </article>
          <article>
            <i aria-hidden="true">▣</i>
            <h3>Apply & Track</h3>
            <p>Keep every application in one place.</p>
          </article>
          <article>
            <i aria-hidden="true">♧</i>
            <h3>Renew on Time</h3>
            <p>Never miss an important deadline.</p>
          </article>
        </div>
      </section>
      <section className="footer-banner" id="about">
        <i aria-hidden="true">💡</i>
        <span>
          <b>Your future starts here</b>
          <small>Create your profile and unlock better scholarship opportunities.</small>
        </span>
        <Link className="primary" href="/signup">
          Create Free Account →
        </Link>
      </section>
    </main>
  );
}
