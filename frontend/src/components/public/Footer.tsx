import { Lock, Terminal } from "lucide-react";
import Link from "next/link";
import type { PublicSocialLink } from "@/types";
import { SocialIcon } from "./SocialIcon";

const FOOTER_LINKS = [
  { href: "/", label: "Home" },
  { href: "/about", label: "About" },
  { href: "/projects", label: "Projects" },
  { href: "/blog", label: "Blog" },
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
    <footer className="border-t border-[var(--border-color)] bg-[var(--bg-card)]/80">
      <div className="mx-auto max-w-6xl px-4 py-12 sm:px-6 lg:px-8">
        <div className="grid gap-8 md:grid-cols-3 md:items-start">
          <div className="space-y-3">
            <Link
              href="/"
              className="inline-flex items-center gap-2.5 text-sm font-bold text-[var(--text-primary)]"
            >
              <span className="flex h-8 w-8 items-center justify-center rounded-lg bg-gradient-to-br from-[#635BFF] to-[#22C7D6] text-white">
                <Terminal className="h-4 w-4" aria-hidden="true" />
              </span>
              <span>{brandName}</span>
            </Link>
            {tagline ? (
              <p className="max-w-xs text-sm leading-relaxed text-[var(--text-secondary)]">
                {tagline}
              </p>
            ) : null}
          </div>

          <nav aria-label="Footer navigation" className="flex flex-wrap gap-x-6 gap-y-2 md:justify-center">
            {FOOTER_LINKS.map((item) => (
              <Link
                key={item.href}
                href={item.href}
                className="text-sm text-[var(--text-secondary)] transition-colors hover:text-[var(--accent-primary)]"
              >
                {item.label}
              </Link>
            ))}
          </nav>

          <div className="flex flex-wrap items-center gap-2.5 md:justify-end">
            {socialLinks.map((link) => (
              <a
                key={`${link.platform}-${link.url}`}
                href={link.url}
                target="_blank"
                rel="noopener noreferrer"
                aria-label={link.label || link.platform}
                title={link.label || link.platform}
                className="inline-flex h-9 w-9 items-center justify-center rounded-lg border border-[var(--border-color)] bg-[var(--bg-primary)] text-[var(--text-secondary)] transition-colors hover:border-[#635BFF]/40 hover:text-[#635BFF]"
              >
                <SocialIcon platform={link.platform} className="h-4 w-4" />
              </a>
            ))}
          </div>
        </div>

        <div className="mt-10 flex flex-col items-center justify-between gap-4 border-t border-[var(--border-color)] pt-6 text-xs text-[var(--text-secondary)] sm:flex-row">
          <p>
            &copy; {currentYear} {brandName}. All rights reserved.
          </p>
          <Link
            href="/admin/login"
            className="inline-flex items-center gap-1.5 rounded-md px-2 py-1 text-[var(--text-secondary)]/80 transition-colors hover:bg-[var(--bg-muted)] hover:text-[var(--text-primary)]"
          >
            <Lock className="h-3 w-3" aria-hidden="true" />
            Admin Login
          </Link>
        </div>
      </div>
    </footer>
  );
}
