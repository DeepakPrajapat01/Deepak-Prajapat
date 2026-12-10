import { Lock } from "lucide-react";
import Link from "next/link";
import type { PublicSocialLink } from "@/types";
import { SocialIcon } from "./SocialIcon";

const FOOTER_LINKS = [
  { href: "/", label: "Home" },
  { href: "/about", label: "About" },
  { href: "/projects", label: "Projects" },
  { href: "/blog", label: "Writing" },
  { href: "/contact", label: "Contact" },
] as const;

export function Footer({
  brandName,
  tagline,
  socialLinks,
}: {
  brandName: string;
  tagline?: string | null;
  socialLinks: PublicSocialLink[];
}) {
  const currentYear = 2026;

  return (
    <footer className="border-t border-[var(--border-color)] bg-[var(--bg-primary)]">
      <div className="mx-auto max-w-6xl px-4 py-12 sm:px-6 lg:px-8">
        <div className="flex flex-col justify-between gap-8 md:flex-row md:items-start">
          <div className="space-y-2.5">
            <Link
              href="/"
              className="inline-flex items-center gap-2.5 text-sm font-semibold tracking-tight text-[var(--text-primary)]"
            >
              <span className="flex h-7 w-7 items-center justify-center rounded-md border border-[var(--border-color)] bg-[var(--bg-card)] font-mono text-xs font-semibold text-[var(--accent-primary)]">
                ~/
              </span>
              <span>{brandName}</span>
            </Link>
            {tagline ? (
              <p className="max-w-sm text-sm leading-relaxed text-[var(--text-secondary)]">
                {tagline}
              </p>
            ) : null}
          </div>

          <div className="flex flex-col gap-5 sm:flex-row sm:items-center sm:gap-10">
            <nav aria-label="Footer navigation" className="flex flex-wrap gap-x-6 gap-y-1">
              {FOOTER_LINKS.map((item) => (
                <Link
                  key={item.href}
                  href={item.href}
                  className="inline-flex min-h-11 items-center text-sm text-[var(--text-secondary)] transition-colors hover:text-[var(--text-primary)] sm:min-h-0"
                >
                  {item.label}
                </Link>
              ))}
            </nav>

            {socialLinks.length > 0 ? (
              <div className="flex flex-wrap items-center gap-2">
                {socialLinks.map((link) => (
                  <a
                    key={`${link.platform}-${link.url}`}
                    href={link.url}
                    target="_blank"
                    rel="noopener noreferrer"
                    aria-label={link.label || link.platform}
                    title={link.label || link.platform}
                    className="inline-flex h-11 w-11 items-center justify-center rounded-lg border border-[var(--border-color)] bg-[var(--bg-card)] text-[var(--text-secondary)] transition-colors hover:border-[var(--accent-primary)]/40 hover:text-[var(--text-primary)] sm:h-8 sm:w-8"
                  >
                    <SocialIcon platform={link.platform} className="h-4 w-4 sm:h-3.5 sm:w-3.5" />
                  </a>
                ))}
              </div>
            ) : null}
          </div>
        </div>

        <div className="mt-10 flex flex-col items-center justify-between gap-4 border-t border-[var(--border-color)] pt-6 text-xs text-[var(--text-secondary)] sm:flex-row">
          <p className="font-mono">
            &copy; {currentYear} {brandName}
          </p>
          <Link
            href="/admin/login"
            className="inline-flex min-h-11 items-center gap-1.5 rounded-md px-2.5 py-1 text-[var(--text-secondary)]/80 transition-colors hover:bg-[var(--bg-muted)] hover:text-[var(--text-primary)] sm:min-h-0"
          >
            <Lock className="h-3 w-3" aria-hidden="true" />
            Admin
          </Link>
        </div>
      </div>
    </footer>
  );
}
