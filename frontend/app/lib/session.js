"use client";

import { useSyncExternalStore } from "react";

// The login session lives in localStorage so it survives a page reload. Components read it
// through useSession(), which re-renders them when the session changes in this tab or another.

const SESSION_KEY = "scholarMateSession";
// Keys written by earlier versions of the app (including a copy of the profile, which is now
// only read from the API). Removed on login and logout.
const OLD_KEYS = ["scholarMateToken", "scholarMateAccount", "scholarMateProfile"];
const CHANGE_EVENT = "scholarmate:session";

const SIGNED_OUT = { ready: true, signedIn: false, user: null, token: null };
const NOT_READY = { ready: false, signedIn: false, user: null, token: null };

let cachedRaw = null;
let cachedSnapshot = SIGNED_OUT;

function parse(raw, fallback) {
  try {
    return raw ? JSON.parse(raw) : fallback;
  } catch {
    return fallback;
  }
}

function readSnapshot() {
  const raw = localStorage.getItem(SESSION_KEY);
  if (raw === cachedRaw) return cachedSnapshot;
  cachedRaw = raw;
  const session = parse(raw, null);
  const valid =
    session?.token && session?.user && new Date(session.expiresAt).getTime() > Date.now();
  cachedSnapshot = valid
    ? { ready: true, signedIn: true, user: session.user, token: session.token }
    : SIGNED_OUT;
  return cachedSnapshot;
}

function subscribe(onChange) {
  window.addEventListener("storage", onChange);
  window.addEventListener(CHANGE_EVENT, onChange);
  return () => {
    window.removeEventListener("storage", onChange);
    window.removeEventListener(CHANGE_EVENT, onChange);
  };
}

function notify() {
  window.dispatchEvent(new Event(CHANGE_EVENT));
}

/** { ready, signedIn, user, token }. `ready` is false during the server render. */
export function useSession() {
  return useSyncExternalStore(subscribe, readSnapshot, () => NOT_READY);
}

/** Read outside React, e.g. by the API client. */
export function getSession() {
  return typeof window === "undefined" ? NOT_READY : readSnapshot();
}

/** Store the login response: { token, expiresAt, user }. */
export function saveSession({ token, expiresAt, user }) {
  OLD_KEYS.forEach((key) => localStorage.removeItem(key));
  localStorage.setItem(SESSION_KEY, JSON.stringify({ token, expiresAt, user }));
  notify();
}

/** Update the signed-in user's name after a profile save. */
export function updateSessionUser(changes) {
  const session = parse(localStorage.getItem(SESSION_KEY), null);
  if (!session) return;
  saveSession({ ...session, user: { ...session.user, ...changes } });
}

export function clearSession() {
  [SESSION_KEY, ...OLD_KEYS].forEach((key) => localStorage.removeItem(key));
  notify();
}

/**
 * Only same-site paths, so a crafted link cannot send the student to another website.
 * "//site" and "/\site" are rejected: browsers treat both as another host.
 */
export function safeNextPath(next, fallback = "/dashboard") {
  return typeof next === "string" && /^\/(?![\/\\])/.test(next) ? next : fallback;
}
