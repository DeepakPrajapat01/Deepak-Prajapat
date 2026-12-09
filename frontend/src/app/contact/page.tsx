import type { Metadata } from "next";
import Link from "next/link";
import { publicEnv } from "@/lib/env";
import { buildPageMetadata } from "@/lib/seo/metadata";

export const metadata: Metadata = buildPageMetadata({
  siteUrl: publicEnv.siteUrl,
  siteName: publicEnv.appName,
  path: "/contact",
  title: "Contact",
  description: "Get in touch for engineering roles, consulting, freelance engagements, or collaboration.",
  type: "website",
});

export default function ContactPage() {
  return (
    <main className="mx-auto flex w-full max-w-3xl flex-1 flex-col gap-6 px-6 py-16">
      <header className="space-y-2">
        <h1 className="text-3xl font-semibold tracking-tight text-neutral-900 dark:text-neutral-50">
          Contact
        </h1>
        <p className="text-base leading-relaxed text-neutral-600 dark:text-neutral-400">
          Reach out for full-time opportunities, architecture consulting, or technical collaboration.
        </p>
      </header>
      <p className="text-sm text-neutral-600 dark:text-neutral-400">
        Inquiry submissions are handled via{" "}
        <code className="font-mono text-xs">/api/v1/public/inquiries</code>.
      </p>
      <div>
        <Link
          href="/"
          className="text-sm font-medium text-neutral-900 underline hover:text-neutral-600 dark:text-neutral-50 dark:hover:text-neutral-300"
        >
          Return home
        </Link>
      </div>
    </main>
  );
}
