import "@testing-library/jest-dom/vitest";
import { cleanup } from "@testing-library/react";
import { afterEach, vi } from "vitest";

// next/image needs Next's image server; in tests a plain <img> is enough.
vi.mock("next/image", () => ({
  default: ({ src, alt, preload: _preload, ...rest }) => (
    // eslint-disable-next-line @next/next/no-img-element
    <img src={typeof src === "string" ? src : src?.src} alt={alt} {...rest} />
  ),
}));

afterEach(() => {
  cleanup();
  localStorage.clear();
});
