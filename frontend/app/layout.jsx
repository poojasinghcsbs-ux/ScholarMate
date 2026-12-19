import "./globals.css";

// Each page sets its own <title> (React puts it in the head), so there is no default here:
// a default would come first in the head and hide the page's own.
export const metadata = {
  description: "Scholarship discovery and application portal",
};

export default function RootLayout({ children }) {
  return (
    <html lang="en">
      <body>
        <a className="skip-link" href="#main">
          Skip to main content
        </a>
        {children}
      </body>
    </html>
  );
}
